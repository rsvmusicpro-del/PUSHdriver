// PUSHdriver Chords 2: root-on-top voicings with full inversions and voice leading.
package de.mossgrabers.controller.ableton.push.view;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.daw.IModel;

/**
 * An expanded chord instrument that keeps the Chords 2 root-on-top layout.
 * The eight physical rows retain their chord-family identities. Columns
 * select the four inversions; the second group adds alternating drop-2/3
 * spacing. Each row uses close-position voice leading from its prior column.
 */
public final class Chords2View extends ChordsView
{
    private static final int OCTAVE = 12;
    private static final int MAX_SHIFTABLE_ROOT = 127 - OCTAVE;

    /** Scale-degree extensions for the eight existing physical chord rows. */
    private static final int [][] VOICING_INTERVALS =
    {
        { 3, 5, 7 },             // Triad expanded to a seventh
        { 5, 8, 10 },            // Power chord with a seventh color
        { 2, 5, 7 },             // Sus2 seventh
        { 4, 5, 7 },             // Sus4 seventh
        { 3, 5, 6, 7 },          // Sixth plus seventh
        { 3, 5, 7, 9 },          // Major-seven color plus ninth
        { 3, 5, 7, 9, 11 },      // Ninth plus eleventh
        { 3, 5, 7, 9, 11, 13 }   // Eleventh plus thirteenth color
    };

    /** Unshifted matrix snapshot, refreshed only when the scale mapping changes. */
    private int [] originalScaleMatrix = new int [0];

    /** Notes held by each physical pad, so note-off matches its note-on voicing. */
    private final Map<Integer, int []> activeChordNotes = new HashMap<> ();

    public Chords2View (final PushControlSurface surface, final IModel model)
    {
        super ("Chords 2", surface, model);
    }

    /** {@inheritDoc} */
    @Override
    protected int [] getScaleMatrix ()
    {
        final int [] matrix = super.getScaleMatrix ();
        this.originalScaleMatrix = matrix.clone ();
        for (int i = 0; i < matrix.length; i++)
        {
            final int note = matrix[i];
            if (note >= 0 && note <= MAX_SHIFTABLE_ROOT)
                matrix[i] = note + OCTAVE;
        }
        return matrix;
    }

    /** {@inheritDoc} */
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

    /** Preserve note-on pitches until the matching physical pad note-off. */
    @Override
    protected int [] getChordNotes (final int key, final int mappedNote, final int row, final int velocity)
    {
        if (velocity == 0)
        {
            final int [] held = this.activeChordNotes.remove (Integer.valueOf (key));
            if (held != null)
                return held;
        }

        final int [] matrix = this.getOriginalScaleMatrix ();
        if (key < 0 || key >= matrix.length || row < 0 || row >= VOICING_INTERVALS.length)
            return new int [0];
        final int root = matrix[key];
        if (root < 0 || root > 127)
            return new int [0];

        final int base = root > MAX_SHIFTABLE_ROOT ? root - OCTAVE : root;
        final int top = root > MAX_SHIFTABLE_ROOT ? root : root + OCTAVE;
        final int columns = this.surface.getPadGrid ().getCols ();
        final int column = (key - 36) % columns;
        final int [] voiced = this.buildVoiceLedVoicing (matrix, key, row, column, base, top);
        if (velocity > 0)
            this.activeChordNotes.put (Integer.valueOf (key), voiced);
        return voiced;
    }

    /**
     * Generate one pad's voicing. The inversion is explicit and deterministic;
     * octave placement is minimized against the preceding column.
     */
    private int [] buildVoiceLedVoicing (final int [] matrix, final int key, final int row, final int column, final int root, final int topRoot)
    {
        final int [] extensions = this.scales.getChord (root, VOICING_INTERVALS[row]);
        final int [] tones = new int [extensions.length + 1];
        tones[0] = root;
        System.arraycopy (extensions, 0, tones, 1, extensions.length);
        Arrays.sort (tones);

        // Four consecutive columns expose root position and all three inversions.
        final int inversion = column % 4;
        for (int i = 0; i < inversion && i < tones.length; i++)
            tones[i] += OCTAVE;
        Arrays.sort (tones);

        // The pad's raised root is already sent by AbstractChordView. When an
        // inversion moves that root into the top voice, omit the duplicate pitch;
        // the third/fifth/seventh may legitimately sit above it in later inversions.
        final int [] filtered = new int [tones.length];
        int count = 0;
        for (int tone: tones)
        {
            if (tone == topRoot)
                continue;
            while (tone > 127 && tone - OCTAVE >= 0)
                tone -= OCTAVE;
            if (tone >= 0 && tone <= 127)
                filtered[count++] = tone;
        }
        final int [] playable = Arrays.copyOf (filtered, count);
        Arrays.sort (playable);

        int [] voiced = playable;
        if (column > 0 && key > 36)
        {
            final int previousRoot = matrix[key - 1];
            if (previousRoot >= 0 && previousRoot <= 127)
            {
                final int previousBase = previousRoot > MAX_SHIFTABLE_ROOT ? previousRoot - OCTAVE : previousRoot;
                final int previousTop = previousRoot > MAX_SHIFTABLE_ROOT ? previousRoot : previousRoot + OCTAVE;
                final int [] previous = this.buildVoiceLedVoicing (matrix, key - 1, row, column - 1, previousBase, previousTop);
                voiced = this.minimizeVoiceMotion (playable, previous);
            }
        }

        // Apply drop spacing after voice leading so octave optimization cannot
        // accidentally undo the requested drop-2/drop-3 voicing.
        if (column >= 4 && voiced.length >= 3)
        {
            final int voiceFromTop = (column & 1) == 0 ? 2 : 3;
            final int voiceIndex = Math.max (0, voiced.length - voiceFromTop);
            voiced[voiceIndex] -= OCTAVE;
            Arrays.sort (voiced);
        }
        return voiced;
    }

    /** Move each ordered voice by the smallest octave displacement toward its prior pitch. */
    private int [] minimizeVoiceMotion (final int [] tones, final int [] previous)
    {
        final int [] result = tones.clone ();
        for (int i = 0; i < result.length; i++)
        {
            final int previousIndex = Math.max (0, previous.length - tones.length) + i;
            final int target = previousIndex < previous.length ? previous[previousIndex] : tones[i];
            int best = tones[i];
            int bestDistance = Integer.MAX_VALUE;
            for (int octave = -4; octave <= 4; octave++)
            {
                final int candidate = tones[i] + octave * OCTAVE;
                if (candidate < 0 || candidate > 127)
                    continue;
                if (i > 0 && candidate <= result[i - 1])
                    continue;
                final int distance = Math.abs (candidate - target);
                if (distance < bestDistance)
                {
                    best = candidate;
                    bestDistance = distance;
                }
            }
            result[i] = best;
        }
        return result;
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
        if (Push1PadGrid.indexForNote (note) < 0 || !this.model.canSelectedTrackHoldNotes ())
            return;

        if (this.isButtonCombination (ButtonID.DELETE))
        {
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
