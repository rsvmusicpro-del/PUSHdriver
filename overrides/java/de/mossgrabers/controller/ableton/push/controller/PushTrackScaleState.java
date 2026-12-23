// Written by PUSHdriver project maintainers.
// Licensed under the same terms as the containing project.
package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.scale.Scales;

import java.util.HashMap;
import java.util.Map;

/**
 * Keeps track-local note-grid navigation independent while leaving the
 * project's musical scale, root and layout shared across all tracks.
 *
 * Track positions are the stable global positions exposed by IItem, not the
 * visible slot index in the eight-track bank. Instrument and effect banks are
 * deliberately namespaced so equal positions cannot share local settings.
 */
public final class PushTrackScaleState
{
    private final Map<String, Map<Integer, State>> states = new HashMap<> ();
    private String activeBank;
    private Integer activePosition;
    private State initialState;


    /**
     * Switch track-local note-grid settings.
     *
     * The selected scale, root note, layout and chromatic mode are project-wide
     * settings owned by the shared Scales model. They are intentionally never
     * snapshotted or restored here.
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

        // Scales is one shared model. Save only track-local navigation before
        // switching; project-wide musical settings must remain untouched.
        if (this.activeBank != null && this.activePosition != null)
            this.states.computeIfAbsent (this.activeBank, ignored -> new HashMap<> ())
                .put (this.activePosition, new State (scales));

        final Map<Integer, State> bankStates = this.states.computeIfAbsent (bank, ignored -> new HashMap<> ());
        final State next = bankStates.get (Integer.valueOf (position));
        (next == null ? this.initialState : next).restore (scales);
        bankStates.put (Integer.valueOf (position), new State (scales));
        this.activeBank = bank;
        this.activePosition = Integer.valueOf (position);
    }


    /**
     * Reapply the active track's local settings without first saving the
     * current shared Scales model. Used after DrivenByMoss performs its
     * track-change view reset.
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
        private final int octave;
        private final int pianoOctave;
        private final int drumOffset;
        private final int drumDefaultOffset;


        State (final Scales scales)
        {
            this.octave = scales.getOctave ();
            this.pianoOctave = scales.getPianoOctave ();
            this.drumOffset = scales.getDrumOffset ();
            this.drumDefaultOffset = scales.getDrumDefaultOffset ();
        }


        void restore (final Scales scales)
        {
            scales.setOctave (this.octave);
            scales.setPianoOctave (this.pianoOctave);
            scales.setDrumDefaultOffset (this.drumDefaultOffset);
            final int currentDrumOffset = scales.getDrumOffset ();
            if (this.drumOffset > currentDrumOffset)
                scales.incDrumOffset (this.drumOffset - currentDrumOffset);
            else if (this.drumOffset < currentDrumOffset)
                scales.decDrumOffset (currentDrumOffset - this.drumOffset);
        }
    }
}
