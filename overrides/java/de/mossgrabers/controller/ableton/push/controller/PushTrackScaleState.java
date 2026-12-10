// Written by PUSHdriver project maintainers.
// Licensed under the same terms as the containing project.
package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.scale.Scale;
import de.mossgrabers.framework.scale.ScaleLayout;
import de.mossgrabers.framework.scale.Scales;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps note-grid settings independent for each track and track-bank context.
 *
 * Track positions are the stable global positions exposed by IItem, not the
 * visible slot index in the eight-track bank. Instrument and effect banks are
 * deliberately namespaced so that equal positions cannot share settings.
 */
public final class PushTrackScaleState
{
    private final Map<String, Map<Integer, State>> states = new HashMap<> ();
    private String activeBank;
    private Integer activePosition;
    private State initialState;


    /**
     * Switch the active track's note-grid settings.
     *
     * @param bank A stable bank namespace ("instrument" or "effect")
     * @param position The track's global position
     * @param scales The controller's shared scale model
     */
    public void onTrackSelected (final String bank, final int position, final Scales scales)
    {
        if (bank == null || bank.isBlank () || position < 0 || scales == null)
            return;

        if (this.initialState == null)
            this.initialState = new State (scales);

        // Scales is one shared model. Save the globally active track before
        // restoring any other bank, not merely when switching within a bank.
        if (this.activeBank != null && this.activePosition != null)
            this.states.computeIfAbsent (this.activeBank, ignored -> new HashMap<> ())
                .put (this.activePosition, new State (scales));

        final Map<Integer, State> bankStates = this.states.computeIfAbsent (bank, ignored -> new HashMap<> ());
        final State next = bankStates.get (position);
        (next == null ? this.initialState : next).restore (scales);
        // Seed the first selected track as well. The controller's view-change
        // lifecycle can reset the shared Scales model immediately after this
        // callback; restoreActiveTrack must already have a snapshot to reapply.
        bankStates.put (position, new State (scales));
        this.activeBank = bank;
        this.activePosition = Integer.valueOf (position);
    }


    /**
     * Reapply the active track's settings without first saving the current
     * shared Scales model. Used after DrivenByMoss performs its track-change
     * view reset, which otherwise overwrites the just-restored drum offset.
     *
     * @param scales The controller's shared scale model
     */
    public void restoreActiveTrack (final Scales scales)
    {
        if (scales == null || this.activeBank == null || this.activePosition == null)
            return;
        final Map<Integer, State> bankStates = this.states.get (this.activeBank);
        if (bankStates == null)
            return;
        final State active = bankStates.get (this.activePosition);
        if (active != null)
            active.restore (scales);
    }


    private static final class State
    {
        private final Scale scale;
        private final int scaleOffset;
        private final ScaleLayout layout;
        private final boolean chromatic;
        private final int octave;
        private final int pianoOctave;
        private final int drumOffset;
        private final int drumDefaultOffset;
        private final int scaleShift;
        private final int semitoneShift;


        State (final Scales scales)
        {
            this.scale = scales.getScale ();
            this.scaleOffset = scales.getScaleOffsetIndex ();
            this.layout = scales.getScaleLayout ();
            this.chromatic = scales.isChromatic ();
            this.octave = scales.getOctave ();
            this.pianoOctave = scales.getPianoOctave ();
            this.drumOffset = scales.getDrumOffset ();
            this.drumDefaultOffset = scales.getDrumDefaultOffset ();
            this.scaleShift = scales.getScaleShift ();
            this.semitoneShift = scales.getSemitoneShift ();
        }


        void restore (final Scales scales)
        {
            scales.setScale (this.scale);
            scales.setScaleOffsetByIndex (this.scaleOffset);
            scales.setScaleLayout (this.layout);
            scales.setChromatic (this.chromatic);
            scales.setOctave (this.octave);
            scales.setPianoOctave (this.pianoOctave);
            scales.setDrumDefaultOffset (this.drumDefaultOffset);
            final int currentDrumOffset = scales.getDrumOffset ();
            if (this.drumOffset > currentDrumOffset)
                scales.incDrumOffset (this.drumOffset - currentDrumOffset);
            else if (this.drumOffset < currentDrumOffset)
                scales.decDrumOffset (currentDrumOffset - this.drumOffset);
            scales.setPlayShift (this.scaleShift, this.semitoneShift);
        }
    }
}
