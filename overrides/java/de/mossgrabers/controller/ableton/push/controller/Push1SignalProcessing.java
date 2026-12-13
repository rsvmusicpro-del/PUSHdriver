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
    private final long [] encoderTimes = new long [11];
    private final boolean [] encoderTimeInitialized = new boolean [11];
    private final int [][] activeNotes = new int [16][128];
    private final Map<String, byte []> visual = new HashMap<> ();
    private final Map<String, byte []> lastVisualSent = new HashMap<> ();
    private final ArrayDeque<byte []> critical = new ArrayDeque<> ();
    private final int criticalCapacity;
    private int [] velocity = identity ();
    private int [] pressureMapping = identity ();
    private boolean filterEnabled;
    private double minCutoff = 1, beta, derivativeCutoff = 1;
    private double acceleration, accelerationExponent = 1, maxGain = 1;

    public Push1SignalProcessing () { this (256); }
    public Push1SignalProcessing (final int capacity)
    {
        if (capacity < 1) throw new IllegalArgumentException ("Critical queue capacity must be positive");
        this.criticalCapacity = capacity;
    }

    public synchronized void setVelocityGamma (final double gamma)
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
    public synchronized int processVelocity (final int value)
    {
        byteValue (value, "Velocity");
        return this.velocity[value];
    }

    public synchronized void setPressureMapping (final int threshold, final double gamma)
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
        this.filterEnabled = enabled;
        this.minCutoff = minCutoff;
        this.beta = beta;
        this.derivativeCutoff = derivativeCutoff;
        for (final Filter [] channelFilters: this.filters)
            Arrays.fill (channelFilters, null);
    }
    public synchronized int processPressure (final int channel, final int note, final int raw, final long timeNanos)
    {
        channel (channel); byteValue (note, "Note"); byteValue (raw, "Pressure");
        final int mapped = this.pressureMapping[raw];
        if (!this.filterEnabled) return mapped;
        Filter filter = this.filters[channel][note];
        if (filter == null)
        {
            filter = new Filter (this.minCutoff, this.beta, this.derivativeCutoff);
            this.filters[channel][note] = filter;
        }
        return clamp ((int) Math.round (filter.apply (mapped, timeNanos)));
    }

    public synchronized void noteOn (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        if (this.activeNotes[channel][note] == 0)
            this.filters[channel][note] = null;
        // Saturate rather than allowing a pathological repeated note-on stream
        // to wrap the overlap counter negative.
        if (this.activeNotes[channel][note] < Integer.MAX_VALUE)
            this.activeNotes[channel][note]++;
    }
    public synchronized void noteOff (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        if (this.activeNotes[channel][note] > 0 && --this.activeNotes[channel][note] == 0)
            this.filters[channel][note] = null;
    }
    public synchronized boolean isNoteActive (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        return this.activeNotes[channel][note] > 0;
    }

    public synchronized void configureEncoderAcceleration (final double strength,
            final double exponent, final double maximumGain)
    {
        if (!Double.isFinite (strength) || strength < 0) throw new IllegalArgumentException ("Invalid acceleration strength");
        positive (exponent, "Acceleration exponent");
        if (!Double.isFinite (maximumGain) || maximumGain < 1) throw new IllegalArgumentException ("Maximum gain must be >= 1");
        this.acceleration = strength; this.accelerationExponent = exponent; this.maxGain = maximumGain;
        Arrays.fill (this.encoderTimeInitialized, false);
    }
    public synchronized int processEncoderDelta (final int control, final long timestampNanos)
    {
        return processEncoderDelta (0, control, timestampNanos);
    }
    public synchronized int processEncoderDelta (final int encoderId, final int control, final long timestampNanos)
    {
        if (encoderId < 0 || encoderId > 10) throw new IllegalArgumentException ("Encoder ID outside [0,10]");
        if (control < 0 || control > 127) throw new IllegalArgumentException ("Encoder byte outside [0,127]");
        final int delta = control < 64 ? control : control - 128;
        if (delta == 0 || this.acceleration == 0) return delta;
        final boolean hadPrior = this.encoderTimeInitialized[encoderId];
        final long prior = this.encoderTimes[encoderId];
        this.encoderTimes[encoderId] = timestampNanos;
        this.encoderTimeInitialized[encoderId] = true;
        if (!hadPrior || timestampNanos <= prior) return delta;
        final long elapsedNanos = timestampNanos - prior;
        if (elapsedNanos <= 0) return delta; // Guard nanoTime wrap/overflow.
        final double dt = Math.max (0.001, Math.min (10, elapsedNanos / 1e9));
        final double speed = 1 / dt;
        final double speedFactor = this.accelerationExponent == 1.0
                ? speed : Math.pow (speed, this.accelerationExponent);
        final double gain = Math.min (this.maxGain, 1 + this.acceleration * speedFactor);
        final double result = delta * gain;
        return result >= 0 ? (int) Math.floor (result + .5) : (int) Math.ceil (result - .5);
    }
    public synchronized void resetEncoderTiming ()
    {
        Arrays.fill (this.encoderTimeInitialized, false);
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
        for (final Filter [] channelFilters: this.filters)
            Arrays.fill (channelFilters, null);
        for (final int [] channelNotes: this.activeNotes)
            Arrays.fill (channelNotes, 0);
        Arrays.fill (this.encoderTimeInitialized, false);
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

    private static final class Filter
    {
        private final double minCutoff, beta, derivativeCutoff;
        private boolean initialized;
        private double raw, filtered, derivative;
        private long time;
        Filter (double minCutoff, double beta, double derivativeCutoff)
        { this.minCutoff=minCutoff; this.beta=beta; this.derivativeCutoff=derivativeCutoff; }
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
