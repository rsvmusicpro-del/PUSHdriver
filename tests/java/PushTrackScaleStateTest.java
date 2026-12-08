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

        state.onTrackSelected ("instrument", 1, scales);
        require (scales.getOctave () == 0, "new track inherits the initial octave, not the previous track");
        require (scales.getPianoOctave () == 0, "new track inherits the initial piano octave");
        require (scales.getScaleOffsetIndex () == 0, "new track inherits the initial scale root");
        require (!scales.isChromatic (), "new track inherits the initial chromatic setting");

        scales.setOctave (-3);
        scales.setPianoOctave (2);
        scales.setScaleOffsetByIndex (4);
        scales.setScale (Scale.MAJOR);
        scales.setScaleLayout (ScaleLayout.FOURTH_UP);
        scales.setChromatic (false);
        scales.setPlayShift (2, 5);
        scales.decDrumOffset (7);

        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getOctave () == 2, "instrument track octave is restored");
        require (scales.getPianoOctave () == -1, "instrument track piano octave is restored");
        require (scales.getScaleOffsetIndex () == 7, "instrument track root is restored");
        require (scales.getScale () == Scale.MINOR, "instrument track scale is restored");
        require (scales.getScaleLayout () == ScaleLayout.THIRD_UP, "instrument track layout is restored");
        require (scales.isChromatic (), "instrument track chromatic setting is restored");
        require (scales.getScaleShift () == 4 && scales.getSemitoneShift () == 9, "instrument track row shifts are restored");

        final int instrumentOctave = scales.getOctave ();
        state.onTrackSelected ("effect", 0, scales);
        scales.setOctave (-1);
        state.onTrackSelected ("instrument", 0, scales);
        require (scales.getOctave () == instrumentOctave, "effect and instrument banks are isolated");
        state.onTrackSelected ("effect", 0, scales);
        require (scales.getOctave () == -1, "effect-bank settings survive switching back from the instrument bank");

        final int beforeInvalidPosition = scales.getOctave ();
        state.onTrackSelected ("instrument", -1, scales);
        require (scales.getOctave () == beforeInvalidPosition, "invalid positions do not mutate scale state");
        System.out.println ("PushTrackScaleStateTest passed.");
    }
}
