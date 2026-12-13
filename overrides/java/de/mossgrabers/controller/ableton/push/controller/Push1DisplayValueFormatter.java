// Written by PUSHdriver maintainers.
// Licensed under the same LGPL-3.0 terms as the pinned DrivenByMoss sources.

package de.mossgrabers.controller.ableton.push.controller;


/**
 * Bounds the Push 1's eight-cell value bars before drawing them.
 *
 * @author PUSHdriver maintainers
 */
public final class Push1DisplayValueFormatter
{
    private static final int BAR_CELLS = 8;
    private static final int HALF_STEPS = BAR_CELLS * 2;


    private Push1DisplayValueFormatter ()
    {
    }


    /**
     * Format a parameter value as eight cells.
     *
     * @param value The value
     * @param maxParam The maximum value
     * @param barsNon The empty-cell glyph
     * @param barsOne The half-cell glyph
     * @param barsTwo The full-cell glyph
     * @return Eight display cells
     */
    public static String formatValue (final int value, final int maxParam, final String barsNon, final String barsOne, final String barsTwo)
    {
        if (maxParam <= 0)
            return barsNon.repeat (BAR_CELLS);

        // Render directly into the final string. The former path allocated an
        // eight-element String[] and joined it for every parameter display.
        final int noOfBars = toHalfSteps (clamp (value, 0, maxParam), maxParam);
        final StringBuilder result = new StringBuilder (BAR_CELLS);
        for (int cell = 0; cell < BAR_CELLS; cell++)
        {
            final int remaining = noOfBars - 2 * cell;
            result.append (remaining >= 2 ? barsTwo : remaining == 1 ? barsOne : barsNon);
        }
        return result.toString ();
    }


    /**
     * Format a parameter value with its modulated position marker.
     *
     * @param modulated The modulated value
     * @param value The base value
     * @param maxParam The maximum value
     * @param barsNon The empty-cell glyph
     * @param barsOne The half-cell glyph
     * @param barsTwo The full-cell glyph
     * @param barsOneLeft The left-half marker glyph
     * @return Eight display cells
     */
    public static String formatModulatedValue (final int modulated, final int value, final int maxParam, final String barsNon, final String barsOne, final String barsTwo, final String barsOneLeft)
    {
        final String [] fields = fillFields (value, maxParam, barsNon, barsOne, barsTwo);
        if (maxParam <= 0)
            return joinFields (fields);

        final int noOfBarsModulated = toHalfSteps (modulated, maxParam);
        final int pos = noOfBarsModulated / 2;
        if (noOfBarsModulated % 2 == 0)
        {
            if (pos > 0)
            {
                final int previous = pos - 1;
                if (fields[previous].equals (barsNon))
                    fields[previous] = barsOneLeft;
                else if (pos < BAR_CELLS && fields[pos].equals (barsOne))
                    fields[previous] = barsTwo;
                else if (pos == BAR_CELLS && fields[previous].equals (barsOne))
                    fields[previous] = barsTwo;
            }
        }
        else if (pos < BAR_CELLS)
        {
            if (fields[pos].equals (barsNon))
                fields[pos] = barsOne;
            else
                fields[pos] = barsTwo;
        }

        return joinFields (fields);
    }


    private static String [] fillFields (final int value, final int maxParam, final String barsNon, final String barsOne, final String barsTwo)
    {
        final String [] fields = new String [BAR_CELLS];
        java.util.Arrays.fill (fields, barsNon);
        if (maxParam <= 0)
            return fields;

        final int boundedValue = clamp (value, 0, maxParam);
        final int noOfBars = toHalfSteps (boundedValue, maxParam);
        int count;
        for (count = 0; count < noOfBars / 2 && count < BAR_CELLS; count++)
            fields[count] = barsTwo;
        if (noOfBars % 2 == 1 && count < BAR_CELLS)
            fields[count] = barsOne;

        return fields;
    }


    /**
     * Format a pan value as a fixed eight-cell, center-out bar.
     *
     * @param pan The pan value
     * @param maxParam The maximum pan value
     * @param barsNon The empty-cell glyph
     * @param barsOne The right half-cell glyph
     * @param barsTwo The full-cell glyph
     * @param barsOneLeft The left half-cell glyph
     * @return Exactly eight display cells
     */
    public static String formatPan (final int pan, final int maxParam, final String barsNon, final String barsOne, final String barsTwo, final String barsOneLeft)
    {
        if (maxParam <= 0)
            return barsNon.repeat (BAR_CELLS);

        final int boundedPan = clamp (pan, 0, maxParam);
        if (maxParam == 1)
            return boundedPan == 0
                ? barsTwo.repeat (BAR_CELLS / 2) + barsNon.repeat (BAR_CELLS / 2)
                : barsNon.repeat (BAR_CELLS / 2) + barsTwo.repeat (BAR_CELLS / 2);

        // Work in doubled coordinates so odd ranges (for example MIDI 0..127)
        // have two equally centered integer values instead of favoring the left.
        final long doubledDistance = Math.abs (2L * boundedPan - maxParam);
        if (doubledDistance <= 1)
            return barsNon.repeat (BAR_CELLS);

        final boolean isLeft = 2L * boundedPan < maxParam;
        final int halfSteps = (int) Math.min (HALF_STEPS, 16L * doubledDistance / (2L * maxParam));
        final StringBuilder side = new StringBuilder (BAR_CELLS / 2);
        final boolean nearEndpoint = boundedPan <= 1 || boundedPan >= maxParam - 1;
        if (nearEndpoint)
            side.append (barsTwo.repeat (BAR_CELLS / 2));
        else
        {
            for (int i = 0; i < halfSteps / 2 && side.length () < BAR_CELLS / 2; i++)
                side.append (barsTwo);
            if (halfSteps % 2 == 1 && side.length () < BAR_CELLS / 2)
                side.append (isLeft ? barsOneLeft : barsOne);
        }

        while (side.length () < BAR_CELLS / 2)
            side.append (barsNon);

        final String result = barsNon.repeat (BAR_CELLS / 2) + side;
        return isLeft ? new StringBuilder (result).reverse ().toString () : result;
    }


    /** Join the fixed eight-cell buffer without the intermediate StringJoiner. */
    private static String joinFields (final String [] fields)
    {
        final StringBuilder result = new StringBuilder (BAR_CELLS);
        for (final String field: fields)
            result.append (field);
        return result.toString ();
    }


    private static int toHalfSteps (final int value, final int maxParam)
    {
        if (maxParam <= 0)
            return 0;
        // Exact round-to-nearest (ties upward) in integer arithmetic:
        // round(16 * value / max) == floor((32 * value + max) / (2 * max)).
        // Clamp before multiplication so every int input is safe and the
        // existing endpoint behavior is preserved without floating-point drift.
        if (value <= 0)
            return 0;
        if (value >= maxParam)
            return HALF_STEPS;
        final long numerator = 2L * HALF_STEPS * value + maxParam;
        final long denominator = 2L * maxParam;
        return (int) (numerator / denominator);
    }


    private static int clamp (final int value, final int minimum, final int maximum)
    {
        return Math.max (minimum, Math.min (maximum, value));
    }
}
