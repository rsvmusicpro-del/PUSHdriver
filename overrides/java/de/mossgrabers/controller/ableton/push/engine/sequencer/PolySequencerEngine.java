// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;


/**
 * Push 1 Poly Sequencer's feature-local grid and scale rules.
 * DrivenByMoss remains the sole owner of musical gestures and clip mutations.
 */
public final class PolySequencerEngine extends AbstractSequencerEngine
{
    private static final int MIDI_NOTE_COUNT = 128;
    private static final int NOTES_PER_OCTAVE = 12;


    public boolean isHardwarePadNote (final int note)
    {
        return Push1PadGrid.indexForNote (note) >= 0;
    }


    public boolean isHardwarePadIndex (final int index)
    {
        return Push1PadGrid.isValidIndex (index);
    }


    /** Convert a bottom-up physical pad row to the top-down Poly clip step index. */
    public int stepForPad (final int x, final int y, final int columns, final int rows)
    {
        if (columns <= 0 || rows <= 0 || x < 0 || x >= columns || y < 0 || y >= rows)
            return -1;

        // Compute in long: valid int dimensions can still overflow the int
        // result when the grid is larger than the Push 1's physical 8x8 pad map.
        final long step = (long) columns * (rows - 1L - y) + x;
        return step > Integer.MAX_VALUE ? -1 : (int) step;
    }


    public boolean isScaleFundamental (final int midiNote, final int scaleOffset)
    {
        return midiNote >= 0 && midiNote < MIDI_NOTE_COUNT
                && scaleOffset >= 0 && scaleOffset < NOTES_PER_OCTAVE
                && Math.floorMod (midiNote, NOTES_PER_OCTAVE) == scaleOffset;
    }
}
