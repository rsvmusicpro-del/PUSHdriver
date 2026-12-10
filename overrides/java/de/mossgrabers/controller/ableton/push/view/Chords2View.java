// PUSHdriver Chords 2 view: root-on-top octave inversion of upstream Chords.
package de.mossgrabers.controller.ableton.push.view;

import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.daw.IModel;

/**
 * Chords view with the root voiced above the unchanged scale-derived chord tones.
 * The upstream chord qualities, scene actions and velocity handling are reused.
 */
public final class Chords2View extends ChordsView
{
    private static final int OCTAVE = 12;
    private static final int MAX_SHIFTABLE_ROOT = 127 - OCTAVE;

    public Chords2View (final PushControlSurface surface, final IModel model)
    {
        super ("Chords 2", surface, model);
    }

    /** {@inheritDoc} */
    @Override
    protected int [] getScaleMatrix ()
    {
        final int [] matrix = super.getScaleMatrix ();
        for (int i = 0; i < matrix.length; i++)
        {
            final int note = matrix[i];
            if (note >= 0 && note <= MAX_SHIFTABLE_ROOT)
                matrix[i] = note + OCTAVE;
        }
        return matrix;
    }

    /** Keep chord extensions in the original octave while the mapped root is raised. */
    @Override
    protected int getChordBaseNote (final int key, final int mappedNote)
    {
        final int [] originalMatrix = super.getScaleMatrix ();
        return key >= 0 && key < originalMatrix.length ? originalMatrix[key] : mappedNote;
    }

    /** {@inheritDoc} */
    @Override
    public void onGridNote (final int note, final int velocity)
    {
        // AbstractChordView indexes its eight chord rows from the physical Push pad note.
        // Reject non-Push notes before either the inherited row lookup or Delete handling.
        if (Push1PadGrid.indexForNote (note) < 0)
            return;

        if (this.isButtonCombination (ButtonID.DELETE))
        {
            final int [] originalMatrix = super.getScaleMatrix ();
            if (note < 0 || note >= originalMatrix.length)
                return;
            final int originalNote = originalMatrix[note];
            if (originalNote < 0 || originalNote > 127)
                return;
            this.model.getNoteClip (8, 128).clearRow (
                this.surface.getConfiguration ().getMidiEditChannel (), originalNote);
            return;
        }
        super.onGridNote (note, velocity);
    }
}
