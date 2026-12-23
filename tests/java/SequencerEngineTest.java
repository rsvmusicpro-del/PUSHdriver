import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.controller.ableton.push.engine.sequencer.AbstractSequencerEngine;
import de.mossgrabers.controller.ableton.push.engine.sequencer.ClassicSequencerEngine;
import de.mossgrabers.controller.ableton.push.engine.sequencer.PolySequencerEngine;
import de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath;

import java.lang.reflect.Field;
import de.mossgrabers.controller.ableton.push.engine.sequencer.SequencerEngine.ActivationToken;

/** Deterministic tests for isolated Push 1 sequencer engine state. */
public final class SequencerEngineTest
{
    private SequencerEngineTest () { }

    public static void main (final String [] args)
    {
        testLifecycleTokens ();
        testDeactivationGenerationOverflow ();
        testFailedActivationRollback ();
        testPush1PadGrid ();
        testClassicPageFollowPolicy ();
        testClassicPagePadGestures ();
        testClassicLoopRangeSizing ();
        testPush1FractionalPageLengths ();
        testPolyGridAndScaleRules ();
        System.out.println ("SequencerEngineTest: all checks passed.");
    }

    private static void testLifecycleTokens ()
    {
        final ClassicSequencerEngine engine = new ClassicSequencerEngine ();
        final ActivationToken first = engine.activate ();
        require (engine.isActive (), "engine activates");
        require (engine.accepts (first), "fresh activation token accepted");
        require (engine.activate ().equals (first), "activation is idempotent");
        engine.deactivate ();
        require (!engine.isActive (), "engine deactivates");
        require (!engine.accepts (first), "deactivation invalidates token");
        final ActivationToken second = engine.activate ();
        require (second.generation () > first.generation (), "reactivation advances generation");
        require (!engine.accepts (first), "old token stays stale after reactivation");
        require (engine.accepts (second), "new token accepted");
    }

    private static void testDeactivationGenerationOverflow ()
    {
        final class CleanupTrackingEngine extends AbstractSequencerEngine
        {
            private int cleanupCalls;

            @Override
            protected void onDeactivated ()
            {
                this.cleanupCalls++;
            }
        }

        final CleanupTrackingEngine engine = new CleanupTrackingEngine ();
        try
        {
            final Field active = AbstractSequencerEngine.class.getDeclaredField ("active");
            final Field generation = AbstractSequencerEngine.class.getDeclaredField ("generation");
            active.setAccessible (true);
            generation.setAccessible (true);
            active.setBoolean (engine, true);
            generation.setLong (engine, Long.MAX_VALUE);
        }
        catch (final ReflectiveOperationException failure)
        {
            throw new AssertionError ("could not prepare exhausted lifecycle generation", failure);
        }

        ArithmeticException overflow = null;
        try
        {
            engine.deactivate ();
        }
        catch (final ArithmeticException expected)
        {
            overflow = expected;
        }

        require (overflow != null, "generation exhaustion remains visible to the caller");
        require (!engine.isActive (), "overflow still invalidates the active lifecycle");
        require (!engine.accepts (new ActivationToken (Long.MAX_VALUE)),
                "inactive engine rejects its final-generation token");
        require (engine.cleanupCalls == 1, "deactivation cleanup runs despite generation exhaustion");
    }

    private static void testFailedActivationRollback ()
    {
        final class FailingActivationEngine extends AbstractSequencerEngine
        {
            private boolean fail = true;
            private boolean failCleanup = true;
            private int cleanupCalls;

            @Override
            protected void onActivated ()
            {
                if (this.fail)
                {
                    this.fail = false;
                    throw new IllegalStateException ("simulated activation failure");
                }
            }

            @Override
            protected void onDeactivated ()
            {
                this.cleanupCalls++;
                if (this.failCleanup)
                    throw new IllegalArgumentException ("simulated rollback cleanup failure");
            }
        }

        final FailingActivationEngine engine = new FailingActivationEngine ();
        IllegalStateException activationFailure = null;
        try
        {
            engine.activate ();
        }
        catch (final IllegalStateException expected)
        {
            activationFailure = expected;
        }

        require (activationFailure != null, "activation hook failure is propagated");
        require (!engine.isActive (), "failed activation rolls back active state");
        require (!engine.accepts (new ActivationToken (1)), "failed generation token is rejected");
        require (engine.generation () == 2, "failed generation is invalidated");
        require (engine.cleanupCalls == 1, "failed activation invokes partial-state cleanup");
        require (activationFailure.getSuppressed ().length == 1
                && activationFailure.getSuppressed ()[0] instanceof IllegalArgumentException,
                "cleanup failure is suppressed without replacing the activation cause");

        engine.failCleanup = false;
        final ActivationToken recovered = engine.activate ();
        require (engine.isActive (), "engine can recover after failed activation");
        require (recovered.generation () == 3, "recovery starts a fresh generation");
        require (engine.accepts (recovered), "recovered generation token is accepted");
        engine.deactivate ();
        require (engine.cleanupCalls == 2, "normal deactivation still invokes cleanup once");
    }

    private static void testPush1PadGrid ()
    {
        require (Push1PadGrid.indexForNote (35) == -1, "note below Push grid rejected");
        require (Push1PadGrid.indexForNote (36) == 0, "first pad note maps to index zero");
        require (Push1PadGrid.indexForNote (99) == 63, "last pad note maps to index 63");
        require (Push1PadGrid.indexForNote (100) == -1, "note above Push grid rejected");
        require (Push1PadGrid.indexForNote (-1) == -1, "negative MIDI note rejected");
        require (Push1PadGrid.noteForIndex (-1) == -1, "negative pad index rejected");
        require (Push1PadGrid.noteForIndex (64) == -1, "pad index 64 rejected");
        require (Push1PadGrid.indexForCoordinate (0, 0) == 0, "bottom-left coordinate maps to first pad");
        require (Push1PadGrid.indexForCoordinate (7, 7) == 63, "top-right coordinate maps to last pad");
        require (Push1PadGrid.indexForCoordinate (8, 0) == -1, "out-of-range column rejected");
        require (Push1PadGrid.indexForCoordinate (0, 8) == -1, "out-of-range row rejected");
        for (int index = 0; index < Push1PadGrid.PAD_COUNT; index++)
        {
            require (Push1PadGrid.indexForNote (Push1PadGrid.noteForIndex (index)) == index,
                    "pad note/index round-trip " + index);
            require (Push1PadGrid.indexForCoordinate (Push1PadGrid.columnForIndex (index),
                    Push1PadGrid.rowForIndex (index)) == index, "pad coordinate round-trip " + index);
        }
    }

    private static void testClassicPageFollowPolicy ()
    {
        final ClassicSequencerEngine engine = new ClassicSequencerEngine ();
        engine.activate ();
        require (engine.shouldFollowPlayhead (), "follow enabled by default");
        engine.onManualPageNavigation ();
        require (!engine.shouldFollowPlayhead (), "manual navigation locks page");
        engine.onPageGesture (2, 2, 0, true, 8, 16);
        require (engine.shouldFollowPlayhead (), "playing page restores follow");
        engine.onPageGesture (2, 1, 0, true, 8, 16);
        require (engine.shouldFollowPlayhead (), "two-pad loop gesture preserves follow");
        engine.onPageGesture (1, 1, 0, true, 8, 16);
        require (!engine.shouldFollowPlayhead (), "non-playing page locks follow");
        engine.onPageGesture (1, 1, 0, false, 8, 16);
        require (!engine.shouldFollowPlayhead (), "missing clip cannot enable follow");
        engine.deactivate ();
        engine.activate ();
        require (engine.shouldFollowPlayhead (), "deactivation resets feature-local page-follow state");
        engine.onPageGesture (1, 1, 127, true, 8, 16);
        require (engine.shouldFollowPlayhead (), "pad-down preserves reset follow state");
        engine.onManualPageNavigation ();
        engine.onPageGesture (1, -1, 0, true, 8, 16);
        require (!engine.shouldFollowPlayhead (), "invalid released page cannot restore follow");
        engine.onPageGesture (1, 1, -1, true, 8, 16);
        require (!engine.shouldFollowPlayhead (), "negative MIDI velocity is ignored");
        engine.onPageGesture (1, 1, 128, true, 8, 16);
        require (!engine.shouldFollowPlayhead (), "out-of-range MIDI velocity is ignored");
        require (ClassicSequencerEngine.pageForStep (17, 8) == 2, "global step maps to page");
        require (ClassicSequencerEngine.pageForStep (-1, 8) == -1, "negative step rejected");
        require (ClassicSequencerEngine.pageForStep (1, 0) == -1, "zero page width rejected");
        require (ClassicSequencerEngine.columnForStepOnPage (17, 2, 8) == 1,
                "step maps to its page-local column");
        require (ClassicSequencerEngine.columnForStepOnPage (16, 2, 8) == 0,
                "first step on page maps to column zero");
        require (ClassicSequencerEngine.columnForStepOnPage (24, 2, 8) == -1,
                "first step after page is rejected");
        require (ClassicSequencerEngine.columnForStepOnPage (17, 1, 8) == -1,
                "step before selected page is rejected");
        require (ClassicSequencerEngine.columnForStepOnPage (Integer.MAX_VALUE, Integer.MAX_VALUE, 8) == -1,
                "page multiplication cannot wrap into a false visible column");
        require (ClassicSequencerEngine.columnForStepOnPage (Integer.MAX_VALUE, 268435455, 8) == 7,
                "largest representable page end remains visible");
        require (ClassicSequencerEngine.columnForStepOnPage (0, -1, 8) == -1,
                "negative page is rejected");
        require (ClassicSequencerEngine.columnForStepOnPage (0, 0, 0) == -1,
                "zero page width is rejected by page-column mapping");
        require (ClassicSequencerEngine.isStepOnPage (23, 2, 8),
                "visible page membership accepts its final step");
        require (!ClassicSequencerEngine.isStepOnPage (24, 2, 8),
                "visible page membership rejects the next page");
    }

    private static void testClassicPagePadGestures ()
    {
        final ClassicSequencerEngine engine = new ClassicSequencerEngine ();
        engine.activate ();

        require (engine.onPagePadEvent (2, 100) == null, "first page press waits for release");
        require (engine.onPagePadEvent (5, 100) == null, "second page press joins the gesture");
        ClassicSequencerEngine.PageGesture gesture = engine.onPagePadEvent (2, 0);
        require (gesture != null && gesture.isLoopGesture ()
                && gesture.firstPage () == 2 && gesture.secondPage () == 5,
                "two-pad loop commits on the first release after both pads are detected");
        require (engine.onPagePadEvent (5, 0) == null,
                "remaining held-pad release is drained without a duplicate gesture");

        require (engine.onPagePadEvent (1, 100) == null, "reverse-order gesture first press");
        require (engine.onPagePadEvent (4, 100) == null, "reverse-order gesture second press");
        gesture = engine.onPagePadEvent (4, 0);
        require (gesture != null && gesture.firstPage () == 1 && gesture.secondPage () == 4,
                "loop commits when the second-pressed pad is released first");
        require (engine.onPagePadEvent (1, 0) == null,
                "remaining first-pad release is drained after reverse-order commit");

        require (engine.onPagePadEvent (3, 100) == null, "single page press waits for release");
        gesture = engine.onPagePadEvent (3, 0);
        require (gesture != null && !gesture.isLoopGesture () && gesture.firstPage () == 3,
                "single pad release selects exactly one page");

        engine.onPagePadEvent (0, 100);
        engine.onPagePadEvent (1, 100);
        engine.onPagePadEvent (2, 100);
        engine.onPagePadEvent (0, 0);
        engine.onPagePadEvent (1, 0);
        require (engine.onPagePadEvent (2, 0) == null, "three-pad chord fails closed");

        engine.onPagePadEvent (6, 100);
        engine.onManualPageNavigation ();
        require (engine.onPagePadEvent (6, 0) == null, "manual arrow navigation cancels an incomplete page gesture");

        engine.onPagePadEvent (6, 100);
        engine.deactivate ();
        engine.activate ();
        require (engine.onPagePadEvent (6, 0) == null, "deactivation clears held page-pad state");
        require (engine.onPagePadEvent (6, 100) == null, "fresh activation accepts a new press");
        gesture = engine.onPagePadEvent (6, 0);
        require (gesture != null && gesture.firstPage () == 6, "fresh activation completes a clean gesture");
        engine.deactivate ();
    }


    private static void testClassicLoopRangeSizing ()
    {
        final ClassicSequencerEngine.LoopRange forward = ClassicSequencerEngine.loopRangeForPages (2, 5, 8);
        require (forward.start () == 16.0, "two selected pages start at the earlier page boundary");
        require (forward.length () == 32.0, "two selected pages define an inclusive 32-beat loop");
        require (forward.end () == 48.0, "loop end follows the exclusive end page");

        final ClassicSequencerEngine.LoopRange reverse = ClassicSequencerEngine.loopRangeForPages (5, 2, 8);
        require (reverse.start () == forward.start () && reverse.length () == forward.length ()
                && reverse.end () == forward.end (), "clip loop sizing is independent of pad press order");

        final ClassicSequencerEngine.LoopRange adjacent = ClassicSequencerEngine.loopRangeForPages (0, 1, 4);
        require (adjacent.start () == 0.0 && adjacent.length () == 8.0 && adjacent.end () == 8.0,
                "adjacent page pads define exactly two pages");

        expectInvalidLoopRange (-1, 1, 8);
        expectInvalidLoopRange (0, ClassicSequencerEngine.PAGE_COUNT, 8);
        expectInvalidLoopRange (3, 3, 8);
        expectInvalidLoopRange (0, 1, 0);
    }

    private static void testPush1FractionalPageLengths ()
    {
        final double [] expected = {8.0, 16.0 / 3.0, 4.0, 8.0 / 3.0, 2.0, 4.0 / 3.0, 1.0, 2.0 / 3.0};
        for (int resolution = 0; resolution < expected.length; resolution++)
        {
            final double pageLength = Push1RhythmicMath.pageLengthInBeats (8, resolution);
            require (Math.abs (pageLength - expected[resolution]) < 1.0e-12,
                    "eight-step page has exact quarter-note duration for resolution " + resolution);

            final ClassicSequencerEngine.LoopRange loop =
                    ClassicSequencerEngine.loopRangeForPages (2, 5, pageLength);
            require (Push1RhythmicMath.firstPageIntersectingLoop (1.25 * pageLength, pageLength) == 1,
                    "loop starting inside a page includes that partially intersected page for resolution " + resolution);
            require (Push1RhythmicMath.exclusiveLoopEndPage (2.25 * pageLength, pageLength) == 3,
                    "loop ending inside a page includes that partially intersected page for resolution " + resolution);
            require (Push1RhythmicMath.firstPageIntersectingLoop (pageLength, pageLength) == 1
                    && Push1RhythmicMath.exclusiveLoopEndPage (2 * pageLength, pageLength) == 2,
                    "exact page boundaries remain half-open for resolution " + resolution);
            require (Math.abs (loop.start () - 2 * expected[resolution]) < 1.0e-12,
                    "fractional loop starts on the first selected page boundary for resolution " + resolution);
            require (Math.abs (loop.length () - 4 * expected[resolution]) < 1.0e-12,
                    "fractional loop includes both selected pages for resolution " + resolution);
            require (Math.abs (loop.end () - 6 * expected[resolution]) < 1.0e-12,
                    "fractional loop ends after the final selected page for resolution " + resolution);
        }

        boolean rejected = false;
        try
        {
            Push1RhythmicMath.pageLengthInBeats (0, 7);
        }
        catch (final IllegalArgumentException expectedFailure)
        {
            rejected = true;
        }
        require (rejected, "zero display columns are rejected");

        expectInvalidLoopRange (-1, 1, 8);
        expectInvalidLoopRange (0, ClassicSequencerEngine.PAGE_COUNT, 8);
        expectInvalidLoopRange (3, 3, 8);
        expectInvalidLoopRange (0, 1, 0);
        expectInvalidLoopRange (0, 1, Double.NaN);
        expectInvalidLoopRange (0, 1, Double.POSITIVE_INFINITY);
    }


    private static void expectInvalidLoopRange (final int first, final int second, final double beatsPerPage)
    {
        boolean rejected = false;
        try
        {
            ClassicSequencerEngine.loopRangeForPages (first, second, beatsPerPage);
        }
        catch (final IllegalArgumentException expected)
        {
            rejected = true;
        }
        require (rejected, "invalid page-loop sizing input must be rejected");
    }


    private static void testPolyGridAndScaleRules ()
    {
        final PolySequencerEngine engine = new PolySequencerEngine ();
        require (engine.isHardwarePadNote (36), "first Push grid note accepted");
        require (engine.isHardwarePadNote (99), "last Push grid note accepted");
        require (!engine.isHardwarePadNote (35), "note below Push grid rejected");
        require (!engine.isHardwarePadNote (100), "note above Push grid rejected");
        require (engine.isHardwarePadIndex (0), "first pad index accepted");
        require (engine.isHardwarePadIndex (63), "last pad index accepted");
        require (!engine.isHardwarePadIndex (64), "out-of-range pad rejected");
        require (engine.stepForPad (0, 0, 8, 4) == 24, "bottom-left pad maps to final matrix row");
        require (engine.stepForPad (7, 3, 8, 4) == 7, "top-right pad maps to step seven");
        require (engine.stepForPad (8, 0, 8, 4) == -1, "invalid column rejected");
        require (engine.stepForPad (0, 4, 8, 4) == -1, "invalid row rejected");
        require (engine.stepForPad (0, 0, Integer.MAX_VALUE, 3) == -1,
                "grid index overflow must fail closed instead of wrapping negative");
        require (engine.stepForPad (0, 0, Integer.MAX_VALUE, 2) == Integer.MAX_VALUE,
                "largest representable grid index must remain valid");
        require (engine.stepForPad (0, 0, Integer.MAX_VALUE, Integer.MAX_VALUE) == -1,
                "maximum grid dimensions must not overflow the returned step index");
        require (engine.isScaleFundamental (62, 2), "scale fundamental recognized");
        require (!engine.isScaleFundamental (63, 2), "non-fundamental pitch rejected");
        require (!engine.isScaleFundamental (128, 2), "invalid MIDI note rejected");
        require (!engine.isScaleFundamental (62, 12), "invalid scale offset rejected");
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }
}
