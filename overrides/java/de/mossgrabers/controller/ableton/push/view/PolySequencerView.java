// Written by Jürgen Moßgraber - mossgrabers.de
// (c) 2017-2023
// Licensed under LGPLv3 - http://www.gnu.org/licenses/lgpl-3.0.txt

package de.mossgrabers.controller.ableton.push.view;

import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.controller.ableton.push.engine.sequencer.PolySequencerEngine;
import de.mossgrabers.controller.ableton.push.engine.sequencer.Push1RhythmicMath;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.controller.hardware.IHwButton;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.daw.clip.INoteClip;
import de.mossgrabers.framework.daw.clip.DefaultStepInfo;
import de.mossgrabers.framework.daw.clip.IStepInfo;
import de.mossgrabers.framework.daw.clip.NotePosition;
import de.mossgrabers.framework.daw.clip.StepState;
import de.mossgrabers.framework.view.sequencer.AbstractPolySequencerView;
import de.mossgrabers.framework.view.AbstractPlayView;
import de.mossgrabers.framework.daw.data.ITrack;


/**
 * The Poly Sequencer view.
 *
 * @author J&uuml;rgen Mo&szlig;graber
 */
public class PolySequencerView extends AbstractPolySequencerView<PushControlSurface, PushConfiguration>
{
    /** The feature-local Push 1 Poly Sequencer engine. */
    private final PolySequencerEngine engine = new PolySequencerEngine ();
    // The inherited Poly renderer aggregates 128 pitches for each visible
    // step. Reuse its tiny scratch objects instead of allocating them on every
    // refresh; getStep's result is consumed synchronously by the renderer.
    private final NotePosition aggregatePosition = new NotePosition ();
    private final DefaultStepInfo aggregateStep = new DefaultStepInfo ();

    @Override
    public void onActivate ()
    {
        super.onActivate ();
        this.engine.activate ();
    }

    @Override
    public void onDeactivate ()
    {
        this.engine.deactivate ();
        // API 17 has no observer-unregister operation for the inherited
        // Poly view. Its observer is routed only while this view is active,
        // so discard any note state whose matching note-off may arrive while
        // another view owns the surface.
        this.keyManager.clearPressedKeys ();
        this.noteMemory.clear ();
        this.copyStep = -1;
        this.lastPressedNoteTime = 0;
        super.onDeactivate ();
    }

    @Override
    public void drawGrid ()
    {
        super.drawGrid ();
    }

    /**
     * Aggregate the visible step without allocating a NotePosition and
     * DefaultStepInfo for every column on every LCD/LED refresh.
     *
     * @param clip The active note clip
     * @param col The visible step
     * @return Reused aggregate; callers in AbstractPolySequencerView consume it immediately
     */
    @Override
    protected IStepInfo getStep (final INoteClip clip, final int col)
    {
        this.aggregatePosition.setChannel (this.configuration.getMidiEditChannel ());
        this.aggregatePosition.setStep (col);
        this.aggregateStep.setState (StepState.OFF);
        this.aggregateStep.setMuted (true);

        for (int note = 0; note < 128; note++)
        {
            this.aggregatePosition.setNote (note);
            final IStepInfo stepInfo = clip.getStep (this.aggregatePosition);
            final StepState state = stepInfo.getState ();
            if (state == StepState.START)
                this.aggregateStep.setState (StepState.START);
            else if (state == StepState.CONTINUE && this.aggregateStep.getState () != StepState.START)
                this.aggregateStep.setState (StepState.CONTINUE);

            if ((state == StepState.START || state == StepState.CONTINUE) && !stepInfo.isMuted ())
            {
                this.aggregateStep.setMuted (false);
                // START + unmuted is the strongest possible aggregate. No
                // later pitch can change either result, so avoid the remaining
                // API-17 note reads on the common occupied-step path.
                if (this.aggregateStep.getState () == StepState.START)
                    break;
            }
        }
        return this.aggregateStep;
    }


    /**
     * Constructor.
     *
     * @param surface The surface
     * @param model The model
     * @param useTrackColor True to use the color of the current track for coloring the octaves
     */
    /**
     * Reject MIDI notes and velocities outside the physical Push 1 pad protocol
     * before the inherited Poly view converts pad coordinates into clip steps.
     *
     * @param note MIDI note number from the Push pad grid
     * @param velocity MIDI note velocity (zero is release)
     */
    @Override
    public void onGridNote (final int note, final int velocity)
    {
        if (!this.isActive () || !this.engine.isHardwarePadNote (note) || velocity < 0 || velocity > 127)
            return;
        super.onGridNote (note, velocity);
    }

    /**
     * Preserve the inherited whole-beat floor contract with exact rational
     * arithmetic for the Push grid's binary and triplet resolutions.
     */
    @Override
    protected int getLengthOfOnePage (final int numOfSteps)
    {
        return Push1RhythmicMath.floorPageLength (numOfSteps, this.getResolutionIndex ());
    }


    public PolySequencerView (final PushControlSurface surface, final IModel model, final boolean useTrackColor)
    {
        super (surface, model, useTrackColor);
    }


    /** {@inheritDoc} */
    @Override
    public void onGridNoteLongPress (final int note)
    {
        if (!this.isActive () || !this.engine.isHardwarePadNote (note))
            return;

        final int index = Push1PadGrid.indexForNote (note);
        if (!this.engine.isHardwarePadIndex (index))
            return;
        final IHwButton padButton = this.surface.getButton (ButtonID.get (ButtonID.PAD1, index));
        if (padButton == null)
            return;
        padButton.setConsumed ();

        final int x = Push1PadGrid.columnForIndex (index);
        final int y = Push1PadGrid.rowForIndex (index);

        if (y < this.numRows - this.numSequencerRows)
            return;

        final INoteClip clip = this.getClip ();
        final int step = this.engine.stepForPad (x, y, this.numColumns, this.numRows);
        if (step < 0)
            return;
        final NotePosition notePosition = new NotePosition (this.configuration.getMidiEditChannel (), step, 0);

        this.clearEditNotes ();
        for (int row = 0; row < 128; row++)
        {
            notePosition.setNote (row);
            if (clip.getStep (notePosition).getState () == StepState.START)
                this.editNote (clip, notePosition, true);
        }
    }


    /** {@inheritDoc} */
    @Override
    protected boolean handleSequencerAreaButtonCombinations (final INoteClip clip, final int channel, final int step)
    {
        if (!this.isActive ())
            return true;

        final boolean isSelectPressed = this.surface.isSelectPressed ();
        final NotePosition notePosition = new NotePosition (channel, step, 0);

        // Change note repeat setting for step
        if (this.surface.isShiftPressed ())
        {
            for (int row = 0; row < 128; row++)
            {
                notePosition.setNote (row);
                if (clip.getStep (notePosition).getState () == StepState.START)
                    this.handleSequencerAreaRepeatOperator (clip, notePosition, 127, !isSelectPressed);
            }
            return true;
        }

        // Add note to edit notes with SELECT
        if (isSelectPressed)
        {
            for (int row = 0; row < 128; row++)
            {
                notePosition.setNote (row);
                if (clip.getStep (notePosition).getState () == StepState.START)
                    this.editNote (clip, notePosition, true);
            }
            return true;
        }

        return super.handleSequencerAreaButtonCombinations (clip, channel, step);
    }
    /**
     * Preserve the selected track's color for the scale fundamental. All
     * other keyboard feedback follows the upstream DrivenByMoss behavior.
     *
     * @param isKeyboardEnabled Whether the track accepts notes
     * @param isRecording Whether recording is active
     * @param track The cursor track
     * @param note The grid note
     * @return The pad color
     */
    @Override
    protected String getGridColor (final boolean isKeyboardEnabled, final boolean isRecording, final ITrack track, final int note)
    {
        if (isKeyboardEnabled)
        {
            // Pressed-note feedback has priority over the resting fundamental
            // tint. Otherwise the fundamental branch masks the same green
            // PLAY/RECORD feedback used by every other selected scale note.
            if (this.keyManager.isKeyPressed (note))
                return isRecording ? AbstractPlayView.COLOR_RECORD : AbstractPlayView.COLOR_PLAY;

            final int mappedNote = this.keyManager.map (note);
            if (this.engine.isScaleFundamental (mappedNote, this.scales.getScaleOffset ()))
                return this.getPadColor (note, this.useDawColors ? track : null);
        }

        return super.getGridColor (isKeyboardEnabled, isRecording, track, note);
    }

}
