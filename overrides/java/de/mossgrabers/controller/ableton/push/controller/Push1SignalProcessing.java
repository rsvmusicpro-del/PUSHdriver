package de.mossgrabers.controller.ableton.push.controller;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

/**
 * Opt-in Push 1 DSP and output-scheduling primitives. Defaults preserve raw MIDI
 * behavior. Note/button edges bypass filters; visual state is coalesced separately
 * from critical MIDI, which is never silently discarded.
 */
public final class Push1SignalProcessing
{
    // Push 1 has a finite MIDI address space: fixed tables avoid boxing, hash
    // lookups and map growth on the pressure/encoder hot paths.
    private final Filter [][] filters = new Filter [16][128];
    private final Object [] channelLocks = new Object [16];
    private final long [] encoderTimes = new long [11];
    private final boolean [] encoderTimeInitialized = new boolean [11];
    private final long [] encoderConfigGeneration = new long [11];
    private final Object [] encoderLocks = new Object [11];
    private final int [][] activeNotes = new int [16][128];
    private final Map<String, byte []> visual = new HashMap<> ();
    private final Map<String, byte []> lastVisualSent = new HashMap<> ();
    private final ArrayDeque<byte []> critical = new ArrayDeque<> ();
    private final int criticalCapacity;
    // Immutable lookup tables are safely published; reads on the MIDI hot path need no monitor.
    private volatile int [] velocity = identity ();
    private volatile int [] pressureMapping = identity ();
    private volatile PressureFilterSettings pressureSettings = new PressureFilterSettings (false, 1, 0, 1, 0);
    private volatile EncoderAccelerationSettings accelerationSettings = new EncoderAccelerationSettings (0, 1, 1, 0);

    public Push1SignalProcessing () { this (256); }
    public Push1SignalProcessing (final int capacity)
    {
        if (capacity < 1) throw new IllegalArgumentException ("Critical queue capacity must be positive");
        this.criticalCapacity = capacity;
        Arrays.setAll (this.channelLocks, ignored -> new Object ());
        Arrays.setAll (this.encoderLocks, ignored -> new Object ());
        Arrays.fill (this.encoderConfigGeneration, -1);
    }

    public void setVelocityGamma (final double gamma)
    {
        positive (gamma, "Velocity gamma");
        final int [] lut = new int [128];
        lut[0] = 0;
        for (int i = 1; i < 128; i++)
            lut[i] = Math.max (lut[i - 1], Math.min (127,
                    (int) Math.round (1 + 126 * Math.pow ((i - 1) / 126.0, gamma))));
        lut[127] = 127;
        this.velocity = lut;
    }
    public int processVelocity (final int value)
    {
        byteValue (value, "Velocity");
        return this.velocity[value];
    }

    public void setPressureMapping (final int threshold, final double gamma)
    {
        if (threshold < 0 || threshold > 127) throw new IllegalArgumentException ("Pressure threshold outside [0,127]");
        positive (gamma, "Pressure gamma");
        final int [] mapping = new int [128];
        int previous = 0;
        for (int raw = 0; raw < mapping.length; raw++)
        {
            final int mapped = threshold == 127 || raw <= threshold ? 0
                    : clamp ((int) Math.round (127 * Math.pow ((raw - threshold)
                            / (double) (127 - threshold), gamma)));
            mapping[raw] = Math.max (previous, mapped);
            previous = mapping[raw];
        }
        // Publish the completed lookup table in one assignment. Pressure events
        // now perform a bounded array read instead of Math.pow on every sample.
        this.pressureMapping = mapping;
    }
    public synchronized void configurePressureFilter (final boolean enabled, final double minCutoff,
            final double beta, final double derivativeCutoff)
    {
        positive (minCutoff, "Minimum cutoff");
        if (!Double.isFinite (beta) || beta < 0) throw new IllegalArgumentException ("Invalid beta");
        positive (derivativeCutoff, "Derivative cutoff");
        final PressureFilterSettings previous = this.pressureSettings;
        this.pressureSettings = new PressureFilterSettings (enabled, minCutoff, beta, derivativeCutoff,
                previous.generation + 1);
    }
    public int processPressure (final int channel, final int note, final int raw, final long timeNanos)
    {
        channel (channel); byteValue (note, "Note"); byteValue (raw, "Pressure");
        synchronized (this.channelLocks[channel])
        {
            final int mapped = this.pressureMapping[raw];
            final PressureFilterSettings settings = this.pressureSettings;
            if (!settings.enabled) return mapped;
            Filter filter = this.filters[channel][note];
            if (filter == null || filter.generation != settings.generation)
            {
                filter = new Filter (settings);
                this.filters[channel][note] = filter;
            }
            return clamp ((int) Math.round (filter.apply (mapped, timeNanos)));
        }
    }

    public void noteOn (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        synchronized (this.channelLocks[channel])
        {
            if (this.activeNotes[channel][note] == 0)
                this.filters[channel][note] = null;
            // Saturate rather than allowing a pathological repeated note-on stream
            // to wrap the overlap counter negative.
            if (this.activeNotes[channel][note] < Integer.MAX_VALUE)
                this.activeNotes[channel][note]++;
        }
    }
    public void noteOff (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        synchronized (this.channelLocks[channel])
        {
            if (this.activeNotes[channel][note] > 0 && --this.activeNotes[channel][note] == 0)
                this.filters[channel][note] = null;
        }
    }
    public boolean isNoteActive (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        synchronized (this.channelLocks[channel])
        {
            return this.activeNotes[channel][note] > 0;
        }
    }

    public synchronized void configureEncoderAcceleration (final double strength,
            final double exponent, final double maximumGain)
    {
        if (!Double.isFinite (strength) || strength < 0) throw new IllegalArgumentException ("Invalid acceleration strength");
        positive (exponent, "Acceleration exponent");
        if (!Double.isFinite (maximumGain) || maximumGain < 1) throw new IllegalArgumentException ("Maximum gain must be >= 1");
        final EncoderAccelerationSettings previous = this.accelerationSettings;
        this.accelerationSettings = new EncoderAccelerationSettings (strength, exponent, maximumGain,
                previous.generation + 1);
    }
    public int processEncoderDelta (final int control, final long timestampNanos)
    {
        return processEncoderDelta (0, control, timestampNanos);
    }
    public int processEncoderDelta (final int encoderId, final int control, final long timestampNanos)
    {
        if (encoderId < 0 || encoderId > 10) throw new IllegalArgumentException ("Encoder ID outside [0,10]");
        if (control < 0 || control > 127) throw new IllegalArgumentException ("Encoder byte outside [0,127]");
        final int delta = control < 64 ? control : control - 128;
        if (delta == 0) return delta;
        synchronized (this.encoderLocks[encoderId])
        {
            final EncoderAccelerationSettings settings = this.accelerationSettings;
            if (this.encoderConfigGeneration[encoderId] != settings.generation)
            {
                this.encoderTimeInitialized[encoderId] = false;
                this.encoderConfigGeneration[encoderId] = settings.generation;
            }
            if (settings.strength == 0) return delta;
            final boolean hadPrior = this.encoderTimeInitialized[encoderId];
            final long prior = this.encoderTimes[encoderId];
            this.encoderTimes[encoderId] = timestampNanos;
            this.encoderTimeInitialized[encoderId] = true;
            if (!hadPrior || timestampNanos <= prior) return delta;
            final long elapsedNanos = timestampNanos - prior;
            if (elapsedNanos <= 0) return delta; // Guard nanoTime wrap/overflow.
            final double dt = Math.max (0.001, Math.min (10, elapsedNanos / 1e9));
            final double speed = 1 / dt;
            final double speedFactor = settings.exponent == 1.0
                    ? speed : Math.pow (speed, settings.exponent);
            final double gain = Math.min (settings.maximumGain, 1 + settings.strength * speedFactor);
            final double result = delta * gain;
            return result >= 0 ? (int) Math.floor (result + .5) : (int) Math.ceil (result - .5);
        }
    }
    public void resetEncoderTiming ()
    {
        for (int encoder = 0; encoder < this.encoderLocks.length; encoder++)
            synchronized (this.encoderLocks[encoder])
            {
                this.encoderTimeInitialized[encoder] = false;
            }
    }

    /** Latest-wins state per visual key; bounded to 512 independent keys. */
    public synchronized void offerVisual (final String key, final byte [] frame)
    {
        if (key == null || key.isBlank () || frame == null) throw new IllegalArgumentException ("Visual key/frame required");
        validateSysEx (frame);
        final byte [] pending = this.visual.get (key);
        final byte [] sent = this.lastVisualSent.get (key);
        if (Arrays.equals (frame, pending) || (pending == null && Arrays.equals (frame, sent)))
            return;
        if (!this.visual.containsKey (key) && this.visual.size () >= 512)
            throw new IllegalStateException ("Visual queue full; force a full refresh after draining");
        this.visual.put (key, Arrays.copyOf (frame, frame.length));
    }
    public synchronized byte [] pollVisual ()
    {
        if (this.visual.isEmpty ()) return null;
        final String key = this.visual.keySet ().iterator ().next ();
        final byte [] frame = this.visual.remove (key);
        this.lastVisualSent.put (key, Arrays.copyOf (frame, frame.length));
        return frame;
    }
    public synchronized int pendingVisualCount () { return this.visual.size (); }

    /** Critical FIFO never drops note-off/panic; full queue raises explicit backpressure. */
    public synchronized void offerCritical (final byte [] message)
    {
        if (message == null || message.length == 0) throw new IllegalArgumentException ("Empty critical MIDI message");
        if (this.critical.size () >= this.criticalCapacity)
            throw new IllegalStateException ("Critical MIDI queue full; retry or fail safe");
        this.critical.addLast (Arrays.copyOf (message, message.length));
    }
    public synchronized byte [] pollCritical () { return this.critical.pollFirst (); }
    public synchronized int pendingCriticalCount () { return this.critical.size (); }

    public synchronized void onReconnect ()
    {
        for (int channel = 0; channel < this.channelLocks.length; channel++)
            synchronized (this.channelLocks[channel])
            {
                Arrays.fill (this.filters[channel], null);
                Arrays.fill (this.activeNotes[channel], 0);
            }
        resetEncoderTiming ();
        this.visual.clear ();
        this.lastVisualSent.clear ();
    }

    public static int pitchBend14 (final int lsb, final int msb)
    {
        byteValue (lsb, "Pitch bend LSB"); byteValue (msb, "Pitch bend MSB");
        return lsb | msb << 7;
    }
    public static int [] splitPitchBend14 (final int value)
    {
        if (value < 0 || value > 16383) throw new IllegalArgumentException ("Pitch bend outside [0,16383]");
        return new int [] {value & 127, value >>> 7 & 127};
    }
    public static void validateChannelVoice (final int status, final int data1, final int data2)
    {
        if (status < 0x80 || status > 0xEF) throw new IllegalArgumentException ("Invalid channel status");
        byteValue (data1, "MIDI data1"); byteValue (data2, "MIDI data2");
    }
    public static void validateSysEx (final byte [] frame)
    {
        if (frame == null || frame.length < 2 || (frame[0] & 255) != 0xF0
                || (frame[frame.length - 1] & 255) != 0xF7) throw new IllegalArgumentException ("Invalid SysEx framing");
        for (int i = 1; i < frame.length - 1; i++)
            if ((frame[i] & 0x80) != 0) throw new IllegalArgumentException ("SysEx payload must be seven-bit");
    }

    private static int [] identity () { final int [] a = new int[128]; for (int i=0;i<128;i++) a[i]=i; return a; }
    private static int clamp (final int x) { return Math.max (0, Math.min (127, x)); }
    private static void byteValue (final int x, final String label)
    { if (x < 0 || x > 127) throw new IllegalArgumentException (label + " outside [0,127]"); }
    private static void channel (final int x)
    { if (x < 0 || x > 15) throw new IllegalArgumentException ("Channel outside [0,15]"); }
    private static void positive (final double x, final String label)
    { if (!Double.isFinite (x) || x <= 0) throw new IllegalArgumentException (label + " must be finite and positive"); }

    private static final class PressureFilterSettings
    {
        private final boolean enabled;
        private final double minCutoff, beta, derivativeCutoff;
        private final long generation;
        PressureFilterSettings (final boolean enabled, final double minCutoff, final double beta,
                final double derivativeCutoff, final long generation)
        {
            this.enabled = enabled;
            this.minCutoff = minCutoff;
            this.beta = beta;
            this.derivativeCutoff = derivativeCutoff;
            this.generation = generation;
        }
    }

    private static final class EncoderAccelerationSettings
    {
        private final double strength, exponent, maximumGain;
        private final long generation;
        EncoderAccelerationSettings (final double strength, final double exponent,
                final double maximumGain, final long generation)
        {
            this.strength = strength;
            this.exponent = exponent;
            this.maximumGain = maximumGain;
            this.generation = generation;
        }
    }

    private static final class Filter
    {
        private final long generation;
        private final double minCutoff, beta, derivativeCutoff;
        private boolean initialized;
        private double raw, filtered, derivative;
        private long time;
        Filter (final PressureFilterSettings settings)
        {
            this.generation = settings.generation;
            this.minCutoff = settings.minCutoff;
            this.beta = settings.beta;
            this.derivativeCutoff = settings.derivativeCutoff;
        }
        double apply (double value, long timestamp)
        {
            if (!this.initialized || timestamp <= this.time)
            { this.initialized=true; this.raw=value; this.filtered=value; this.derivative=0; this.time=timestamp; return value; }
            final long elapsedNanos = timestamp - this.time;
            // System.nanoTime has an arbitrary origin and can be negative. If
            // subtraction overflows despite a forward timestamp, use the same
            // bounded maximum interval as a stale sample instead of a 1 us snap.
            final double dt = elapsedNanos <= 0 ? .250
                    : Math.max (1e-6, Math.min (.250, elapsedNanos / 1e9));
            final double dx=(value-this.raw)/dt;
            this.derivative=lowpass (dx, this.derivative, alpha (dt, this.derivativeCutoff));
            final double cutoff=this.minCutoff+this.beta*Math.abs (this.derivative);
            this.filtered=lowpass (value, this.filtered, alpha (dt, cutoff));
            this.raw=value; this.time=timestamp; return this.filtered;
        }
        private static double alpha (final double dt, final double cutoff)
        {
            final double tau = 1 / (2 * Math.PI * cutoff);
            return dt / (dt + tau);
        }
        private static double lowpass (double x,double previous,double a) { return a*x+(1-a)*previous; }
    }
}
