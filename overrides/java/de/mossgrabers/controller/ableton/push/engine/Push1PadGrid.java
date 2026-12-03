// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine;

/**
 * Stateless address and coordinate contract for the physical Push 1 8x8 pad grid.
 * MIDI note 36 is the bottom-left pad; row indexes increase from bottom to top.
 */
public final class Push1PadGrid
{
    public static final int FIRST_NOTE = 36;
    public static final int PAD_COUNT = 64;
    public static final int COLUMNS = 8;
    public static final int ROWS = 8;

    private Push1PadGrid ()
    {
        // Utility class.
    }

    /** Return the bottom-up, row-major physical pad index, or -1 for a non-pad MIDI note. */
    public static int indexForNote (final int note)
    {
        final int index = note - FIRST_NOTE;
        return isValidIndex (index) ? index : -1;
    }

    /** Return the MIDI note for a bottom-up physical pad index, or -1 when invalid. */
    public static int noteForIndex (final int index)
    {
        return isValidIndex (index) ? FIRST_NOTE + index : -1;
    }

    public static boolean isValidIndex (final int index)
    {
        return index >= 0 && index < PAD_COUNT;
    }

    /**
     * Return a bottom-up, row-major physical pad index.
     *
     * @param column zero-based column from left to right
     * @param row zero-based row from bottom to top
     * @return the physical pad index, or -1 when either coordinate is outside the grid
     */
    public static int indexForCoordinate (final int column, final int row)
    {
        if (column < 0 || column >= COLUMNS || row < 0 || row >= ROWS)
            return -1;
        return row * COLUMNS + column;
    }

    public static int columnForIndex (final int index)
    {
        return isValidIndex (index) ? index % COLUMNS : -1;
    }

    /** Return the physical row from the bottom, or -1 when the index is invalid. */
    public static int rowForIndex (final int index)
    {
        return isValidIndex (index) ? index / COLUMNS : -1;
    }
}
