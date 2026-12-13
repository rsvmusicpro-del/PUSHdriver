import de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath;
import de.mossgrabers.framework.controller.valuechanger.TwosComplementValueChanger;
import de.mossgrabers.framework.scale.Scale;
import de.mossgrabers.framework.scale.ScaleLayout;
import de.mossgrabers.framework.scale.Scales;

/** Exact-arithmetic and compatibility tests for Push 1 melodic/rhythmic grids. */
public final class Push1MusicalMathTest
{
    private Push1MusicalMathTest () { }

    public static void main (final String [] args)
    {
        testExactRhythmicPageLengths ();
        testScaleGridCompatibility ();
        System.out.println ("Push1MusicalMathTest: exact rhythm arithmetic and scale-grid compatibility passed.");
    }

    private static void testExactRhythmicPageLengths ()
    {
        final int [] numerator = {1, 2, 1, 1, 1, 1, 1, 1};
        final int [] denominator = {1, 3, 2, 3, 4, 6, 8, 12};
        for (int resolution = 0; resolution < numerator.length; resolution++)
        {
            for (int steps = -4096; steps <= 4096; steps++)
            {
                final int expected = (int) Math.floorDiv ((long) steps * numerator[resolution], denominator[resolution]);
                require (Push1RhythmicMath.floorPageLength (steps, resolution) == expected,
                        "exact rational page length " + steps + "/" + resolution);
            }
            require (Push1RhythmicMath.floorPageLength (Integer.MAX_VALUE, resolution)
                    == (int) Math.floorDiv ((long) Integer.MAX_VALUE * numerator[resolution], denominator[resolution]),
                    "large step count does not overflow");
        }
        expectInvalid (() -> Push1RhythmicMath.floorPageLength (8, -1));
        expectInvalid (() -> Push1RhythmicMath.floorPageLength (8, 8));
    }

    private static void testScaleGridCompatibility ()
    {
        final Scales scales = new Scales (new TwosComplementValueChanger (128, 1), 0, 128, 8, 8);
        for (final ScaleLayout layout : ScaleLayout.values ())
        {
            scales.setScaleLayout (layout);
            for (final Scale scale : Scale.values ())
            {
                scales.setScale (scale);
                final int [] actual = scales.getActiveMatrix ();
                final int [] expected = legacyScaleMatrix (scale, layout, 8, 8);
                require (actual.length == expected.length, "scale matrix size " + scale + "/" + layout);
                for (int i = 0; i < actual.length; i++)
                    require (actual[i] == expected[i], "scale matrix unchanged " + scale + "/" + layout + "/" + i);
            }
        }
    }

    /** Independent characterization of the pinned DrivenByMoss 19.2.2 mapping. */
    private static int [] legacyScaleMatrix (final Scale scale, final ScaleLayout layout, final int rows, final int columns)
    {
        final int [] matrix = new int [rows * columns];
        final int [] intervals = scale.getIntervals ();
        final int len = intervals.length;
        final boolean isUp = layout.ordinal () % 2 == 0;
        final int centerOffset = layout == ScaleLayout.EIGHT_UP_CENTER || layout == ScaleLayout.EIGHT_RIGHT_CENTER ? -3 : 0;
        int dx = 1;
        int dy = switch (layout)
        {
            case FOURTH_UP, FOURTH_RIGHT -> 3;
            case THIRD_UP, THIRD_RIGHT -> 2;
            case SEQUENT_UP -> rows;
            case SEQUENT_RIGHT -> columns;
            case STAGGERED_UP, STAGGERED_RIGHT -> len - 2;
            default -> 7;
        };
        if (layout == ScaleLayout.EIGHT_UP || layout == ScaleLayout.EIGHT_RIGHT
                || layout == ScaleLayout.EIGHT_UP_CENTER || layout == ScaleLayout.EIGHT_RIGHT_CENTER)
            dy = len;
        if (layout == ScaleLayout.STAGGERED_UP || layout == ScaleLayout.STAGGERED_RIGHT)
        {
            dx = 2;
            while (dy > 1 && (dy & 1) == 0)
                dy /= 2;
        }
        for (int row = 0; row < rows; row++)
            for (int column = 0; column < columns; column++)
            {
                final int y = isUp ? row : column;
                final int x = isUp ? column : row;
                int offset = y * dy + x * dx + centerOffset;
                int octave = offset / len;
                if (offset < 0)
                {
                    offset = len + offset;
                    octave = offset / len - 1;
                }
                matrix[row * columns + column] = octave * 12 + intervals[offset % len];
            }
        return matrix;
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }

    private static void expectInvalid (final Runnable operation)
    {
        try
        {
            operation.run ();
            throw new AssertionError ("Invalid resolution index was accepted");
        }
        catch (final IllegalArgumentException expected)
        {
            // Expected.
        }
    }
}
