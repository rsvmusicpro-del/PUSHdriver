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
    private final Map<Integer, Filter> filters = new HashMap<> ();
    private final Map<Integer, Long> encoderTimes = new HashMap<> ();
    private final Map<Integer, Integer> activeNotes = new HashMap<> ();
    private final Map<String, byte []> visual = new HashMap<> ();
    private final Map<String, byte []> lastVisualSent = new HashMap<> ();
    private final ArrayDeque<byte []> critical = new ArrayDeque<> ();
    private final int criticalCapacity;
    private int [] velocity = identity ();
    private int pressureThreshold;
    private double pressureGamma = 1;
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
        this.pressureThreshold = threshold;
        this.pressureGamma = gamma;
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
        this.filters.clear ();
    }
    public synchronized int processPressure (final int channel, final int note, final int raw, final long timeNanos)
    {
        channel (channel); byteValue (note, "Note"); byteValue (raw, "Pressure");
        final int mapped = this.pressureThreshold == 127 || raw <= this.pressureThreshold ? 0
                : clamp ((int) Math.round (127 * Math.pow ((raw - this.pressureThreshold)
                        / (double) (127 - this.pressureThreshold), this.pressureGamma)));
        if (!this.filterEnabled) return mapped;
        final int key = channel * 128 + note;
        return clamp ((int) Math.round (this.filters.computeIfAbsent (key,
                ignored -> new Filter (this.minCutoff, this.beta, this.derivativeCutoff)).apply (mapped, timeNanos)));
    }

    public synchronized void noteOn (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        final int key = channel * 128 + note;
        if (!this.activeNotes.containsKey (key))
            this.filters.remove (key);
        this.activeNotes.merge (key, 1, Integer::sum);
    }
    public synchronized void noteOff (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        final int key = channel * 128 + note;
        final Integer count = this.activeNotes.get (key);
        if (count != null)
        {
            if (count <= 1)
            {
                this.activeNotes.remove (key);
                this.filters.remove (key);
            }
            else
                this.activeNotes.put (key, count - 1);
        }
    }
    public synchronized boolean isNoteActive (final int channel, final int note)
    {
        channel (channel); byteValue (note, "Note");
        return this.activeNotes.containsKey (channel * 128 + note);
    }

    public synchronized void configureEncoderAcceleration (final double strength,
            final double exponent, final double maximumGain)
    {
        if (!Double.isFinite (strength) || strength < 0) throw new IllegalArgumentException ("Invalid acceleration strength");
        positive (exponent, "Acceleration exponent");
        if (!Double.isFinite (maximumGain) || maximumGain < 1) throw new IllegalArgumentException ("Maximum gain must be >= 1");
        this.acceleration = strength; this.accelerationExponent = exponent; this.maxGain = maximumGain;
        this.encoderTimes.clear ();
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
        final Long prior = this.encoderTimes.put (encoderId, timestampNanos);
        if (prior == null || timestampNanos <= prior) return delta;
        final double dt = Math.max (0.001, Math.min (10, (timestampNanos - prior) / 1e9));
        final double gain = Math.min (this.maxGain, 1 + this.acceleration * Math.pow (1 / dt, this.accelerationExponent));
        final double result = delta * gain;
        return result >= 0 ? (int) Math.floor (result + .5) : (int) Math.ceil (result - .5);
    }
    public synchronized void resetEncoderTiming () { this.encoderTimes.clear (); }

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
        this.filters.clear (); this.encoderTimes.clear (); this.activeNotes.clear (); this.visual.clear (); this.lastVisualSent.clear ();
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
            final double dt=Math.max (1e-6, Math.min (.250, (timestamp-this.time)/1e9));
            final double dx=(value-this.raw)/dt;
            this.derivative=lowpass (dx, this.derivative, alpha (dt, this.derivativeCutoff));
            final double cutoff=this.minCutoff+this.beta*Math.abs (this.derivative);
            this.filtered=lowpass (value, this.filtered, alpha (dt, cutoff));
            this.raw=value; this.time=timestamp; return this.filtered;
        }
        private static double alpha (double dt,double cutoff)
        { final double tau=1/(2*Math.PI*cutoff); return 1/(1+tau/dt); }
        private static double lowpass (double x,double previous,double a) { return a*x+(1-a)*previous; }
    }
}
