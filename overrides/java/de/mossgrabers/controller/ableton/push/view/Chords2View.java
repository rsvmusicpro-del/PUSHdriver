// PUSHdriver Chords 2 view: root-on-top octave inversion of upstream Chords.
package de.mossgrabers.controller.ableton.push.view;

import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.daw.IModel;

/**
 * Chords view with the root voiced above its scale-derived chord tones.
 * The voicing adapts at the top of the MIDI range to keep every note in bounds.
 * Upstream chord qualities, scene actions and velocity handling are reused.
 */
public final class Chords2View extends ChordsView
{
    private static final int OCTAVE = 12;
    private static final int MAX_SHIFTABLE_ROOT = 127 - OCTAVE;
    /** Unshifted matrix snapshot, refreshed only when the scale mapping changes. */
    private int [] originalScaleMatrix = new int [0];

    public Chords2View (final PushControlSurface surface, final IModel model)
    {
        super ("Chords 2", surface, model);
    }

    /** {@inheritDoc} */
    @Override
    protected int [] getScaleMatrix ()
    {
        final int [] matrix = super.getScaleMatrix ();
        // getChordBaseNote is queried for every pad event. Retain the source
        // matrix here instead of cloning it again for every played chord.
        this.originalScaleMatrix = matrix.clone ();
        for (int i = 0; i < matrix.length; i++)
        {
            final int note = matrix[i];
            if (note >= 0 && note <= MAX_SHIFTABLE_ROOT)
                matrix[i] = note + OCTAVE;
        }
        return matrix;
    }

    /**
     * Keep the played root above the chord tones throughout the MIDI range.
     * Below the upper octave boundary the root is raised; above it the chord
     * base is lowered instead, so no note is clipped or wrapped.
     */
    @Override
    protected int getChordBaseNote (final int key, final int mappedNote)
    {
        final int [] originalMatrix = this.getOriginalScaleMatrix ();
        if (key < 0 || key >= originalMatrix.length)
            return mappedNote;

        final int originalRoot = originalMatrix[key];
        if (originalRoot < 0 || originalRoot > 127)
            return mappedNote;

        return originalRoot > MAX_SHIFTABLE_ROOT ? originalRoot - OCTAVE : originalRoot;
    }

    /** Return the unshifted scale snapshot, initializing it lazily if needed. */
    private int [] getOriginalScaleMatrix ()
    {
        if (this.originalScaleMatrix.length == 0)
            this.originalScaleMatrix = super.getScaleMatrix ();
        return this.originalScaleMatrix;
    }


    /** {@inheritDoc} */
    @Override
    public void onGridNote (final int note, final int velocity)
    {
        // AbstractChordView indexes its eight chord rows from the physical Push pad note.
        // Reject non-Push notes before either the inherited row lookup or Delete handling.
        if (Push1PadGrid.indexForNote (note) < 0 || !this.model.canSelectedTrackHoldNotes ())
            return;

        if (this.isButtonCombination (ButtonID.DELETE))
        {
            // A pad can have a valid source-scale note while the active mapping
            // deliberately blocks it (for example, the first row in a compact
            // keyboard layout). Delete must honor the playable mapping too.
            final int mappedNote = this.keyManager.map (note);
            if (mappedNote < 0 || mappedNote > 127)
                return;
            final int [] originalMatrix = this.getOriginalScaleMatrix ();
            if (note < 0 || note >= originalMatrix.length)
                return;
            final int originalNote = originalMatrix[note];
            if (originalNote < 0 || originalNote > 127)
                return;
            this.model.getNoteClip (8, 128).clearRow (
                    this.surface.getConfiguration ().getMidiEditChannel (), originalNote);
            return;
        }
        // An unmapped pad can occur at the edge of a scale or after a mapping
        // change. Do not pass -1 into Scales.getChord (or emit malformed MIDI).
        final int mappedNote = this.keyManager.map (note);
        if (mappedNote < 0 || mappedNote > 127 || velocity < 0 || velocity > 127)
            return;

        super.onGridNote (note, velocity);
    }
}
