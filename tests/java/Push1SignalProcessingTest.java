import de.mossgrabers.controller.ableton.push.controller.Push1SignalProcessing;

/** Exhaustive boundary and invariant tests for opt-in Push 1 signal processing. */
public final class Push1SignalProcessingTest
{
    private Push1SignalProcessingTest () { }

    public static void main (final String [] args)
    {
        final Push1SignalProcessing dsp = new Push1SignalProcessing (2);
        for (int i = 0; i <= 127; i++)
            check (dsp.processVelocity (i) == i, "default velocity path must be identity");
        dsp.setVelocityGamma (2.0);
        int previous = 0;
        for (int i = 0; i <= 127; i++)
        {
            final int shaped = dsp.processVelocity (i);
            check (shaped >= previous && shaped >= 0 && shaped <= 127, "velocity LUT monotonic and bounded");
            previous = shaped;
        }
        check (dsp.processVelocity (0) == 0 && dsp.processVelocity (127) == 127, "velocity endpoints");
        dsp.setVelocityGamma (1.0);
        for (int i = 0; i <= 127; i++)
            check (dsp.processVelocity (i) == i, "gamma=1 identity");

        // Independently verify the complete pressure lookup domain for all
        // thresholds and representative response curves. This guards the
        // exact mapping while moving Math.pow out of the per-sample path.
        for (final double gamma: new double [] {0.5, 1.0, 2.0})
            for (int threshold = 0; threshold <= 127; threshold++)
            {
                dsp.setPressureMapping (threshold, gamma);
                int priorPressure = -1;
                for (int raw = 0; raw <= 127; raw++)
                {
                    final int expected = threshold == 127 || raw <= threshold ? 0
                            : (int) Math.round (127 * Math.pow ((raw - threshold) / (double) (127 - threshold), gamma));
                    final int actual = dsp.processPressure (0, 60, raw, 0);
                    check (actual == expected, "pressure LUT matches independent formula");
                    check (actual >= priorPressure, "pressure LUT remains monotonic");
                    priorPressure = actual;
                }
            }

        dsp.setPressureMapping (0, 1.0);
        for (int i = 0; i <= 127; i++)
            check (dsp.processPressure (0, 60, i, i * 1_000_000L) == i, "default pressure mapping identity");
        dsp.setPressureMapping (24, 1.0);
        check (dsp.processPressure (0, 60, 23, 200_000_000L) == 0, "pressure dead zone");
        check (dsp.processPressure (0, 60, 127, 201_000_000L) == 127, "pressure maximum");
        dsp.setPressureMapping (127, 1.0);
        check (dsp.processPressure (0, 60, 127, 202_000_000L) == 0, "threshold 127 avoids divide-by-zero");

        dsp.setPressureMapping (0, 1.0);
        dsp.configurePressureFilter (true, 1.0, 0.02, 1.0);
        final int first = dsp.processPressure (0, 60, 20, 1_000_000_000L);
        final int smoothed = dsp.processPressure (0, 60, 100, 1_010_000_000L);
        check (first == 20 && smoothed >= first && smoothed <= 100, "One Euro filter bounded response");
        check (dsp.processPressure (0, 61, 100, 1_010_000_000L) == 100, "pressure filters are per note");
        final int wrappedTimePressure = dsp.processPressure (2, 64, 100, Long.MIN_VALUE);
        final int afterNanoTimeWrap = dsp.processPressure (2, 64, 100, Long.MAX_VALUE);
        check (afterNanoTimeWrap >= wrappedTimePressure && afterNanoTimeWrap <= 100,
                "overflowing nanoTime interval remains finite and bounded");
        dsp.noteOn (0, 62);
        dsp.noteOn (0, 62);
        dsp.processPressure (0, 62, 20, 2_000_000_000L);
        final int overlappingPressure = dsp.processPressure (0, 62, 100, 2_010_000_000L);
        dsp.noteOff (0, 62);
        final int retainedPressure = dsp.processPressure (0, 62, 100, 2_020_000_000L);
        check (retainedPressure >= overlappingPressure && retainedPressure < 100,
                "pressure filter remains active while an overlapping note is held");
        check (dsp.isNoteActive (0, 62), "overlapping note-on tracking");
        dsp.noteOff (0, 62);
        check (!dsp.isNoteActive (0, 62), "final note-off clears active note");
        dsp.onReconnect ();
        check (!dsp.isNoteActive (0, 62), "reconnect clears note state");

        dsp.configureEncoderAcceleration (0, 1, 1);
        check (dsp.processEncoderDelta (1, 1_000_000L) == 1, "default encoder acceleration bypass");
        dsp.configureEncoderAcceleration (0.001, 1.0, 4.0);
        dsp.processEncoderDelta (0, 1, 1_000_000L);
        check (dsp.processEncoderDelta (0, 1, 2_000_000L) > 1, "fast repeated detent acceleration");
        check (dsp.processEncoderDelta (1, 127, 3_000_000L) < 0, "negative encoder direction preserved");
        dsp.resetEncoderTiming ();
        dsp.processEncoderDelta (2, 1, Long.MIN_VALUE);
        check (dsp.processEncoderDelta (2, 1, Long.MAX_VALUE) == 1,
                "overflowing nanoTime interval does not create a false acceleration gain");
        dsp.resetEncoderTiming ();

        check (Push1SignalProcessing.pitchBend14 (0, 64) == 8192, "pitch bend centre");
        check (Push1SignalProcessing.pitchBend14 (127, 127) == 16383, "pitch bend maximum");
        for (int i = 0; i <= 16383; i++)
        {
            final int [] bytes = Push1SignalProcessing.splitPitchBend14 (i);
            check (Push1SignalProcessing.pitchBend14 (bytes[0], bytes[1]) == i, "14-bit pitch bend round trip");
        }
        Push1SignalProcessing.validateChannelVoice (0x90, 60, 100);
        expectInvalid (() -> Push1SignalProcessing.validateChannelVoice (0xF0, 60, 100));
        expectInvalid (() -> Push1SignalProcessing.validateChannelVoice (0x90, 128, 100));
        Push1SignalProcessing.validateSysEx (new byte [] {(byte) 0xF0, 1, 2, (byte) 0xF7});
        expectInvalid (() -> Push1SignalProcessing.validateSysEx (new byte [] {(byte) 0xF0, (byte) 0x80, (byte) 0xF7}));

        final byte [] oldFrame = {(byte) 0xF0, 1, (byte) 0xF7};
        final byte [] newFrame = {(byte) 0xF0, 2, (byte) 0xF7};
        dsp.offerVisual ("pad-1", oldFrame);
        dsp.offerVisual ("pad-1", newFrame);
        check (dsp.pendingVisualCount () == 1, "visual queue coalesces same key");
        check (dsp.pollVisual ()[1] == 2, "visual queue retains newest state");
        dsp.offerVisual ("pad-1", new byte [] {(byte) 0xF0, 2, (byte) 0xF7});
        check (dsp.pendingVisualCount () == 0, "unchanged visual frame is not resent");
        dsp.offerVisual ("pad-1", new byte [] {(byte) 0xF0, 3, (byte) 0xF7});
        check (dsp.pendingVisualCount () == 1, "changed visual frame is scheduled");
        dsp.pollVisual ();
        dsp.offerCritical (new byte [] {(byte) 0x80, 60, 0});
        dsp.offerCritical (new byte [] {(byte) 0x90, 61, 100});
        check (dsp.pendingCriticalCount () == 2, "critical queue preserves every event");
        expectInvalid (() -> dsp.offerCritical (new byte [] {(byte) 0x80, 62, 0}));
        check (dsp.pollCritical ()[0] == (byte) 0x80, "critical FIFO order");
        check (dsp.pollCritical ()[0] == (byte) 0x90, "critical FIFO order second");

        testConcurrentHotPaths ();

        expectInvalid (() -> dsp.setVelocityGamma (Double.NaN));
        expectInvalid (() -> dsp.setPressureMapping (128, 1));
        expectInvalid (() -> dsp.configureEncoderAcceleration (-1, 1, 2));
        System.out.println ("Push 1 signal processing passed: velocity/pressure boundaries, One Euro isolation, note lifecycle, encoder acceleration, MIDI validation, 14-bit pitch bend, visual coalescing and critical FIFO.");
    }


    /** Independent MIDI channels/encoders remain safe while immutable DSP profiles are republished. */
    private static void testConcurrentHotPaths ()
    {
        final Push1SignalProcessing concurrent = new Push1SignalProcessing ();
        concurrent.configurePressureFilter (true, 1.0, 0.02, 1.0);
        final java.util.concurrent.atomic.AtomicReference<Throwable> failure =
                new java.util.concurrent.atomic.AtomicReference<> ();
        final Thread [] workers = new Thread [5];
        for (int worker = 0; worker < workers.length - 1; worker++)
        {
            final int channel = worker;
            final int encoder = worker;
            workers[worker] = new Thread (() -> {
                try
                {
                    for (int i = 0; i < 25000; i++)
                    {
                        final long now = System.nanoTime ();
                        concurrent.noteOn (channel, 60);
                        final int pressure = concurrent.processPressure (channel, 60, i & 127, now);
                        concurrent.noteOff (channel, 60);
                        final int accelerated = concurrent.processEncoderDelta (encoder, 1, now);
                        if (pressure < 0 || pressure > 127 || accelerated < 1)
                            throw new AssertionError ("Concurrent DSP output escaped MIDI bounds");
                    }
                }
                catch (final Throwable error)
                {
                    failure.compareAndSet (null, error);
                }
            }, "push1-dsp-" + worker);
            workers[worker].start ();
        }
        workers[4] = new Thread (() -> {
            try
            {
                for (int i = 0; i < 1000; i++)
                {
                    concurrent.setPressureMapping (i & 31, 0.5 + (i % 3) * 0.5);
                    concurrent.configurePressureFilter (true, 0.8 + (i % 2), 0.02, 1.0);
                    concurrent.configureEncoderAcceleration (0.0005, 1.0, 2.0 + (i % 3));
                }
            }
            catch (final Throwable error)
            {
                failure.compareAndSet (null, error);
            }
        }, "push1-dsp-profile-publisher");
        workers[4].start ();
        for (final Thread worker: workers)
            try
            {
                worker.join (10000);
                if (worker.isAlive ())
                    throw new AssertionError ("Concurrent DSP worker timed out: " + worker.getName ());
            }
            catch (final InterruptedException interrupted)
            {
                Thread.currentThread ().interrupt ();
                throw new AssertionError ("Interrupted while joining concurrent DSP worker", interrupted);
            }
        if (failure.get () != null)
            throw new AssertionError ("Concurrent DSP stress failed", failure.get ());
        for (int channel = 0; channel < 4; channel++)
            check (!concurrent.isNoteActive (channel, 60), "concurrent note lifecycle returned to idle");
    }

    private static void check (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }

    private static void expectInvalid (final Runnable operation)
    {
        try
        {
            operation.run ();
            throw new AssertionError ("Invalid input was accepted");
        }
        catch (final IllegalArgumentException | IllegalStateException expected)
        {
            // Expected boundary rejection.
        }
    }
}
