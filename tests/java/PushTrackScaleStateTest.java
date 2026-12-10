import de.mossgrabers.controller.ableton.push.controller.PushTrackScaleState;
import de.mossgrabers.framework.controller.valuechanger.TwosComplementValueChanger;
import de.mossgrabers.framework.scale.Scale;
import de.mossgrabers.framework.scale.ScaleLayout;
import de.mossgrabers.framework.scale.Scales;

/** Regression tests for per-track Push note-grid settings. */
public final class PushTrackScaleStateTest
{
    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }


    public static void main (final String [] args)
    {
        final Scales scales = new Scales (new TwosComplementValueChanger (128, 1), 0, 128, 8, 8);
        final PushTrackScaleState state = new PushTrackScaleState ();

        state.onTrackSelected ("instrument", 0, scales);
        scales.setOctave (2);
        scales.setPianoOctave (-1);
        scales.setScaleOffsetByIndex (7);
        scales.setScale (Scale.MINOR);
        scales.setScaleLayout (ScaleLayout.THIRD_UP);
        scales.setChromatic (true);
        scales.setPlayShift (4, 9);
        scales.incDrumOffset (12);
        final int trackZeroDrumOffset = scales.getDrumOffset ();
        scales.setDrumDefaultOffset (7);

        state.onTrackSelected ("instrument", 1, scales);
        require (scales.getOctave () == 0, "new track inherits the initial octave, not the previous track");
        require (scales.getPianoOctave () == 0, "new track inherits the initial piano octave");
        require (scales.getScaleOffsetIndex () == 0, "new track inherits the initial scale root");
        require (!scales.isChromatic (), "new track inherits the initial chromatic setting");
        require (scales.getDrumOffset () == 36, "new track inherits the initial drum offset");
        require (scales.getDrumDefaultOffset () == 16, "new track inherits the initial drum scroll increment");

        scales.setOctave (-3);
        scales.setPianoOctave (2);
        scales.setScaleOffsetByIndex (4);
        scales.setScale (Scale.MAJOR);
        scales.setScaleLayout (ScaleLayout.FOURTH_UP);
        scales.setChromatic (false);
        scales.setPlayShift (2, 5);
        scales.decDrumOffset (7);
        require (scales.getDrumOffset () == 29, "second track drum offset is independently editable");
        scales.setDrumDefaultOffset (11);

        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getOctave () == 2, "instrument track octave is restored");
        require (scales.getPianoOctave () == -1, "instrument track piano octave is restored");
        require (scales.getScaleOffsetIndex () == 7, "instrument track root is restored");
        require (scales.getScale () == Scale.MINOR, "instrument track scale is restored");
        require (scales.getScaleLayout () == ScaleLayout.THIRD_UP, "instrument track layout is restored");
        require (scales.isChromatic (), "instrument track chromatic setting is restored");
        require (scales.getScaleShift () == 4 && scales.getSemitoneShift () == 9, "instrument track row shifts are restored");
        require (scales.getDrumOffset () == trackZeroDrumOffset, "instrument track drum offset is restored");
        require (scales.getDrumDefaultOffset () == 7, "instrument track drum scroll increment is restored");

        final int instrumentOctave = scales.getOctave ();
        state.onTrackSelected ("effect", 0, scales);
        scales.setOctave (-1);
        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getOctave () == instrumentOctave, "effect and instrument banks are isolated");
        state.onTrackSelected ("effect", 0, scales);
        require (scales.getOctave () == -1, "effect-bank settings survive switching back from the instrument bank");
        require (scales.getDrumOffset () == 36, "effect bank keeps an independent initial drum offset");
        require (scales.getDrumDefaultOffset () == 16, "effect bank keeps an independent initial drum scroll increment");

        final int beforeInvalidPosition = scales.getOctave ();
        state.onTrackSelected ("instrument", -1, scales);
        require (scales.getOctave () == beforeInvalidPosition, "invalid positions do not mutate scale state");
        testPostViewResetRestore ();
        testFirstTrackPostViewResetRestore ();
        testDrumOffsetBoundaries ();
        System.out.println ("PushTrackScaleStateTest passed.");
    }


    private static void testPostViewResetRestore ()
    {
        final Scales scales = new Scales (new TwosComplementValueChanger (128, 1), 0, 128, 8, 8);
        final PushTrackScaleState state = new PushTrackScaleState ();
        state.onTrackSelected ("instrument", 0, scales);
        scales.incDrumOffset (32);
        state.onTrackSelected ("instrument", 1, scales);
        scales.incDrumOffset (16);
        // Persist track 1 once by leaving it, then return to it so the
        // post-reset path exercises an already remembered per-track value.
        state.onTrackSelected ("instrument", 0, scales);
        state.onTrackSelected ("instrument", 1, scales);

        // Simulate AbstractControllerSetup.updateView() resetting the shared
        // drum offset after the selected track has already been restored.
        scales.resetDrumOctave ();
        require (scales.getDrumOffset () != 68, "view-reset simulation changed the active track offset");
        state.restoreActiveTrack (scales);
        require (scales.getDrumOffset () == 52, "post-view-reset reconciliation restores the active track offset");

        // Reconciliation must not save the reset value over the remembered
        // state. Switching away and back must still recover the original value.
        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getDrumOffset () == 68, "post-reset restore did not preserve the outgoing track's offset");
        state.onTrackSelected ("instrument", 1, scales);
        require (scales.getDrumOffset () == 52, "post-reset restore overwrote the active track's saved offset");
    }


    private static void testFirstTrackPostViewResetRestore ()
    {
        final Scales scales = new Scales (new TwosComplementValueChanger (128, 1), 0, 128, 8, 8);
        scales.incDrumOffset (16);
        final PushTrackScaleState state = new PushTrackScaleState ();

        // The first selected track has no outgoing track from which to inherit
        // a snapshot. Its initial state must still survive DrivenByMoss' view reset.
        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getDrumOffset () == 52, "first selected track starts with the captured drum offset");
        scales.resetDrumOctave ();
        require (scales.getDrumOffset () != 52, "view reset changes the first track drum offset");
        state.restoreActiveTrack (scales);
        require (scales.getDrumOffset () == 52, "first selected track snapshot restores after view reset");
    }


    private static void testDrumOffsetBoundaries ()
    {
        final Scales scales = new Scales (new TwosComplementValueChanger (128, 1), 0, 128, 8, 8);
        final PushTrackScaleState state = new PushTrackScaleState ();
        state.onTrackSelected ("instrument", 0, scales);
        scales.decDrumOffset (1000);
        require (scales.getDrumOffset () == 4, "drum offset lower bound is four");
        state.onTrackSelected ("instrument", 1, scales);
        scales.incDrumOffset (1000);
        require (scales.getDrumOffset () == 100, "drum offset upper bound is one hundred");
        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getDrumOffset () == 4, "lower-bound drum offset survives track switching");
        state.onTrackSelected ("instrument", 1, scales);
        require (scales.getDrumOffset () == 100, "upper-bound drum offset survives track switching");
    }
}
