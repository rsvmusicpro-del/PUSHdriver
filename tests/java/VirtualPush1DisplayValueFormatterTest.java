// Copyright (C) 2026 PUSHdriver contributors
// Licensed under the same LGPLv3 terms as the adapted DrivenByMoss controller code.

import de.mossgrabers.controller.ableton.push.controller.Push1DisplayValueFormatter;


/** Regression tests for bounded Push 1 LCD value and pan bars. */
public final class VirtualPush1DisplayValueFormatterTest
{
    private static final String EMPTY = "-";
    private static final String HALF = ">";
    private static final String FULL = "#";
    private static final String LEFT_HALF = "<";


    private VirtualPush1DisplayValueFormatterTest ()
    {
    }


    public static void main (final String [] args)
    {
        check (Push1DisplayValueFormatter.formatValue (0, 127, EMPTY, HALF, FULL), "--------",
            "minimum value must produce eight empty cells");
        check (Push1DisplayValueFormatter.formatValue (127, 127, EMPTY, HALF, FULL), "########",
            "maximum value must produce eight full cells");
        check (Push1DisplayValueFormatter.formatValue (-100, 127, EMPTY, HALF, FULL), "--------",
            "negative values must clamp safely");
        check (Push1DisplayValueFormatter.formatValue (Integer.MAX_VALUE, 127, EMPTY, HALF, FULL), "########",
            "values above maximum must clamp safely");
        check (Push1DisplayValueFormatter.formatValue (127, 0, EMPTY, HALF, FULL), "--------",
            "zero maximum must produce an empty bar");

        check (Push1DisplayValueFormatter.formatPan (63, 127, EMPTY, HALF, FULL, LEFT_HALF), "--------",
            "lower center value in an odd range must remain centered");
        check (Push1DisplayValueFormatter.formatPan (64, 127, EMPTY, HALF, FULL, LEFT_HALF), "--------",
            "upper center value in an odd range must remain centered");
        check (Push1DisplayValueFormatter.formatPan (0, 127, EMPTY, HALF, FULL, LEFT_HALF), "####----",
            "minimum pan must fill the left edge");
        check (Push1DisplayValueFormatter.formatPan (1, 127, EMPTY, HALF, FULL, LEFT_HALF), "####----",
            "near-minimum pan must match the near-maximum endpoint");
        check (Push1DisplayValueFormatter.formatPan (126, 127, EMPTY, HALF, FULL, LEFT_HALF), "----####",
            "penultimate pan value must fill the right edge");
        check (Push1DisplayValueFormatter.formatPan (127, 127, EMPTY, HALF, FULL, LEFT_HALF), "----####",
            "maximum pan must fill the right edge");
        check (Push1DisplayValueFormatter.formatPan (-100, 127, EMPTY, HALF, FULL, LEFT_HALF), "####----",
            "negative pan values must clamp to the left edge");
        check (Push1DisplayValueFormatter.formatPan (Integer.MAX_VALUE, 127, EMPTY, HALF, FULL, LEFT_HALF), "----####",
            "pan values above maximum must clamp to the right edge");
        check (Push1DisplayValueFormatter.formatPan (127, 0, EMPTY, HALF, FULL, LEFT_HALF), "--------",
            "zero pan maximum must be safe");
        check (Push1DisplayValueFormatter.formatPan (0, 1, EMPTY, HALF, FULL, LEFT_HALF), "####----",
            "single-step range minimum must be left aligned");
        check (Push1DisplayValueFormatter.formatPan (1, 1, EMPTY, HALF, FULL, LEFT_HALF), "----####",
            "single-step range maximum must be right aligned");
        check (Push1DisplayValueFormatter.formatPan (0, Integer.MAX_VALUE, EMPTY, HALF, FULL, LEFT_HALF), "####----",
            "extreme pan range minimum must remain bounded");
        check (Push1DisplayValueFormatter.formatPan (Integer.MAX_VALUE, Integer.MAX_VALUE, EMPTY, HALF, FULL, LEFT_HALF), "----####",
            "extreme pan range maximum must remain bounded");

        check (Push1DisplayValueFormatter.formatModulatedValue (Integer.MAX_VALUE, Integer.MIN_VALUE,
            Integer.MAX_VALUE, EMPTY, HALF, FULL, LEFT_HALF),
            expectedModulatedValue (Integer.MAX_VALUE, Integer.MIN_VALUE, Integer.MAX_VALUE),
            "modulated value integer extremes");
        check (Push1DisplayValueFormatter.formatModulatedValue (-100, 0, 127, EMPTY, HALF, FULL, LEFT_HALF),
            expectedModulatedValue (-100, 0, 127), "negative modulation clamp");
        check (Push1DisplayValueFormatter.formatModulatedValue (Integer.MAX_VALUE, 0, 127, EMPTY, HALF, FULL, LEFT_HALF),
            expectedModulatedValue (Integer.MAX_VALUE, 0, 127), "positive modulation clamp");
        check (Push1DisplayValueFormatter.formatModulatedValue (127, 127, 0, EMPTY, HALF, FULL, LEFT_HALF),
            "--------", "zero maximum modulation must be safe");

        testAllSevenBitValueRanges ();
        testAllSevenBitPanRanges ();
        testAllSevenBitModulationPositions ();

        System.out.println ("Virtual Push 1 display value formatter passed: bounded values, modulation, symmetric pan and integer extremes.");
    }


    /**
     * Verify every finite seven-bit value against an integer-only nearest-half-cell oracle.
     * round(16 * value / max) is computed as floor((32 * value + max) / (2 * max)),
     * avoiding floating-point reuse of the production implementation.
     */
    private static void testAllSevenBitValueRanges ()
    {
        for (int max = 1; max <= 127; max++)
            for (int value = 0; value <= max; value++)
            {
                final int halfSteps = (int) ((32L * value + max) / (2L * max));
                final StringBuilder expected = new StringBuilder (8);
                for (int cell = 0; cell < 8; cell++)
                {
                    final int remaining = halfSteps - 2 * cell;
                    expected.append (remaining >= 2 ? FULL : remaining == 1 ? HALF : EMPTY);
                }
                check (Push1DisplayValueFormatter.formatValue (value, max, EMPTY, HALF, FULL),
                    expected.toString (), "seven-bit value quantization " + value + "/" + max);
            }
    }


    /**
     * Check fixed width, center, outward monotonicity and left/right reflection
     * for every pan value in every positive seven-bit maximum range.
     */
    private static void testAllSevenBitPanRanges ()
    {
        for (int max = 1; max <= 127; max++)
        {
            final int centerLow = max / 2;
            final int centerHigh = (max + 1) / 2;
            for (int pan = 0; pan <= max; pan++)
            {
                final String actual = Push1DisplayValueFormatter.formatPan (
                    pan, max, EMPTY, HALF, FULL, LEFT_HALF);
                checkLength (actual, 8, "seven-bit pan width " + pan + "/" + max);

                // Swap the half-cell direction on the mirrored side, then reverse
                // the string. The result must exactly match the original side.
                final String mirrored = Push1DisplayValueFormatter.formatPan (
                    max - pan, max, EMPTY, LEFT_HALF, FULL, HALF);
                check (actual, new StringBuilder (mirrored).reverse ().toString (),
                    "seven-bit pan reflection " + pan + "/" + max);
            }

            for (int pan = 0; pan < centerLow; pan++)
            {
                final int current = filledHalfSteps (Push1DisplayValueFormatter.formatPan (
                    pan, max, EMPTY, HALF, FULL, LEFT_HALF));
                final int next = filledHalfSteps (Push1DisplayValueFormatter.formatPan (
                    pan + 1, max, EMPTY, HALF, FULL, LEFT_HALF));
                if (current < next)
                    throw new AssertionError ("Pan fill must not increase toward center: "
                        + pan + "/" + max);
            }

            for (int pan = centerHigh; pan < max; pan++)
            {
                final int current = filledHalfSteps (Push1DisplayValueFormatter.formatPan (
                    pan, max, EMPTY, HALF, FULL, LEFT_HALF));
                final int next = filledHalfSteps (Push1DisplayValueFormatter.formatPan (
                    pan + 1, max, EMPTY, HALF, FULL, LEFT_HALF));
                if (current > next)
                    throw new AssertionError ("Pan fill must not decrease away from center: "
                        + pan + "/" + max);
            }

            // A two-value range (0..1) has no integer center and is
            // deliberately rendered as hard left / hard right by the formatter.
            if (max == 1)
                continue;

            if (max % 2 == 0)
                check (Push1DisplayValueFormatter.formatPan (
                    centerLow, max, EMPTY, HALF, FULL, LEFT_HALF),
                    "--------", "even pan range center " + max);
            else
            {
                check (Push1DisplayValueFormatter.formatPan (
                    centerLow, max, EMPTY, HALF, FULL, LEFT_HALF),
                    "--------", "odd pan lower center " + max);
                check (Push1DisplayValueFormatter.formatPan (
                    centerHigh, max, EMPTY, HALF, FULL, LEFT_HALF),
                    "--------", "odd pan upper center " + max);
            }
        }
    }


    /** Verify all 16,384 base/modulated pairs against an integer-only marker oracle. */
    private static void testAllSevenBitModulationPositions ()
    {
        for (int value = 0; value <= 127; value++)
            for (int modulated = 0; modulated <= 127; modulated++)
                check (Push1DisplayValueFormatter.formatModulatedValue (
                    modulated, value, 127, EMPTY, HALF, FULL, LEFT_HALF),
                    expectedModulatedValue (modulated, value, 127),
                    "seven-bit modulation " + modulated + " over " + value);
    }


    /**
     * Independent integer-only model of the base bar and modulation marker.
     * It deliberately avoids the production formatter's floating-point
     * quantizer and checks the exact marker cell, not just output width.
     */
    private static String expectedModulatedValue (final int modulated, final int value, final int maxParam)
    {
        final String [] fields = new String [8];
        for (int index = 0; index < fields.length; index++)
            fields[index] = EMPTY;
        if (maxParam <= 0)
            return String.join ("", fields);

        final int boundedValue = Math.max (0, Math.min (value, maxParam));
        final int baseHalfSteps = (int) ((32L * boundedValue + maxParam) / (2L * maxParam));
        for (int index = 0; index < fields.length; index++)
        {
            final int remaining = baseHalfSteps - 2 * index;
            fields[index] = remaining >= 2 ? FULL : remaining == 1 ? HALF : EMPTY;
        }

        final int boundedModulated = Math.max (0, Math.min (modulated, maxParam));
        final int markerHalfSteps = (int) ((32L * boundedModulated + maxParam) / (2L * maxParam));
        final int position = markerHalfSteps / 2;
        if (markerHalfSteps % 2 == 0)
        {
            if (position > 0)
            {
                final int previous = position - 1;
                if (EMPTY.equals (fields[previous]))
                    fields[previous] = LEFT_HALF;
                else if (position < fields.length && HALF.equals (fields[position]))
                    fields[previous] = FULL;
                else if (position == fields.length && HALF.equals (fields[previous]))
                    fields[previous] = FULL;
            }
        }
        else if (position < fields.length)
            fields[position] = EMPTY.equals (fields[position]) ? HALF : FULL;

        return String.join ("", fields);
    }


    private static int filledHalfSteps (final String bar)
    {
        int result = 0;
        for (int index = 0; index < bar.length (); index++)
        {
            final char cell = bar.charAt (index);
            if (cell == FULL.charAt (0))
                result += 2;
            else if (cell == HALF.charAt (0) || cell == LEFT_HALF.charAt (0))
                result++;
        }
        return result;
    }


    private static void check (final String actual, final String expected, final String label)
    {
        if (!expected.equals (actual))
            throw new AssertionError (label + ": expected '" + expected + "', got '" + actual + "'");
    }


    private static void checkLength (final String actual, final int expected, final String label)
    {
        if (actual.length () != expected)
            throw new AssertionError (label + ": expected " + expected + " cells, got " + actual.length ());
    }
}
