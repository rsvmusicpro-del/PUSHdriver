// PUSHdriver Poly Sequencer hybrid interaction layer.
// The upstream DrivenByMoss implementation remains untouched.
package de.mossgrabers.controller.ableton.push.view;

import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.framework.controller.ButtonID;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.daw.clip.INoteClip;
import de.mossgrabers.framework.daw.clip.IStepInfo;
import de.mossgrabers.framework.daw.clip.NotePosition;
import de.mossgrabers.framework.daw.clip.StepState;
import de.mossgrabers.framework.utils.ButtonEvent;
import de.mossgrabers.framework.view.AbstractPlayView;
import de.mossgrabers.framework.view.sequencer.AbstractPolySequencerView;
import de.mossgrabers.framework.view.sequencer.AbstractSequencerView;

import java.util.HashSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;


/**
 * Poly Sequencer with persistent chord selection and non-destructive note insertion.
 *
 * <p>The lower four rows remain the scale-aware note keyboard. Holding Select while
 * touching a lower pad toggles that pitch in the persistent selection without
 * sending a note. Holding a sequencer step exposes its starting pitches in the
 * lower grid; touching one of those pitches removes only that note from the step.
 * Selected pitches can then be added to any number of steps without clearing
 * notes already present there.</p>
 */
public class PolySequencerView extends AbstractPolySequencerView<PushControlSurface, PushConfiguration>
{
    private static final int DEFAULT_SELECTED_VELOCITY = 100;

    private final Set<Integer> selectedPitches = new HashSet<> ();
    private final Map<Integer, Integer> selectedVelocities = new HashMap<> ();
    private int inspectionStep = -1;
    private boolean selectModifierPressed;
    private boolean selectHandlersRegistered;


    /**
     * Constructor.
     *
     * @param surface The surface
     * @param model The model
     * @param useTrackColor True to use the current track color for the keyboard
     */
    public PolySequencerView (final PushControlSurface surface, final IModel model, final boolean useTrackColor)
    {
        super (surface, model, useTrackColor);
    }


    /** {@inheritDoc} */
    @Override
    public void onActivate ()
    {
        super.onActivate ();
        this.selectModifierPressed = this.surface.isSelectPressed ();

        // Push buttons are registered after view construction by the setup's
        // layout phase, so attach handlers lazily on the first activation.
        if (!this.selectHandlersRegistered)
        {
            this.surface.getButton (ButtonID.SELECT).addEventHandler (ButtonEvent.DOWN, event -> {
                this.selectModifierPressed = true;
                if (this.isActive ())
                    this.updateNoteMapping ();
            });
            this.surface.getButton (ButtonID.SELECT).addEventHandler (ButtonEvent.UP, event -> {
                this.selectModifierPressed = false;
                if (this.isActive ())
                    this.updateNoteMapping ();
            });
            this.selectHandlersRegistered = true;
        }

        this.updateNoteMapping ();
    }


    /** {@inheritDoc} */
    @Override
    public void updateNoteMapping ()
    {
        final int [] matrix = this.scales.getNoteMatrix ();
        final int startNote = this.scales.getStartNote ();
        for (int i = startNote + this.sequencerSteps; i < this.scales.getEndNote (); i++)
            matrix[i] = -1;

        // Keep the KeyManager's scale map intact so the view can still
        // identify which lower pad the user selected. Filter only the DAW's
        // note-input translation table while Select is held.
        this.delayedUpdateNoteMapping (matrix);
        if (this.selectModifierPressed)
        {
            // Evaluate held keys when the delayed mapping task runs, after the
            // upstream note observer has had time to consume a note-off.
            this.surface.scheduleTask ( () -> {
                final int [] noteInputMatrix = this.scales.getNoteMatrix ();
                for (int i = startNote + this.sequencerSteps; i < this.scales.getEndNote (); i++)
                    noteInputMatrix[i] = -1;
                for (int i = startNote; i < startNote + this.sequencerSteps; i++)
                {
                    final int mappedNote = noteInputMatrix[i];
                    if (mappedNote < 0 || !this.keyManager.isKeyPressed (mappedNote))
                        noteInputMatrix[i] = -1;
                }
                this.surface.setKeyTranslationTable (this.scales.translateMatrixToGrid (noteInputMatrix));
            }, 6);
        }
    }


    /** {@inheritDoc} */
    @Override
    public void onGridNote (final int note, final int velocity)
    {
        if (!this.model.canSelectedTrackHoldNotes ())
            return;

        final int index = note - 36;
        if (index < 0 || index >= this.numColumns * this.numRows)
            return;

        final int y = index / this.numColumns;
        if (y < this.numRows - this.numSequencerRows)
        {
            this.handleNoteArea (note, velocity);
            return;
        }

        if (this.isActive ())
            this.handleSequencerArea (index % this.numColumns, y, velocity);
    }


    /** {@inheritDoc} */
    @Override
    protected void handleNoteArea (final int note, final int velocity)
    {
        final int mappedNote = this.keyManager.map (note);
        if (mappedNote < 0)
            return;

        if (this.surface.isSelectPressed ())
        {
            if (velocity > 0)
            {
                if (!this.selectedPitches.add (Integer.valueOf (mappedNote)))
                {
                    this.selectedPitches.remove (Integer.valueOf (mappedNote));
                    this.selectedVelocities.remove (Integer.valueOf (mappedNote));
                    this.noteMemory.remove (Integer.valueOf (mappedNote));
                }
                else
                {
                    final Integer selectedVelocity = Integer.valueOf (Math.max (1, Math.min (127, velocity)));
                    this.selectedVelocities.put (Integer.valueOf (mappedNote), selectedVelocity);
                    this.noteMemory.put (Integer.valueOf (mappedNote), selectedVelocity);
                }
            }
            else
            {
                this.keyManager.setAllKeysPressed (mappedNote, 0);
                // A note which was already sounding when Select was pressed
                // must still pass its note-off before its pad is filtered.
                this.updateNoteMapping ();
            }
            return;
        }

        // In chord-inspection mode, a normal lower-pad press removes only the
        // corresponding note. It does not clear the other notes in the chord.
        if (this.inspectionStep >= 0)
        {
            if (velocity > 0)
            {
                final NotePosition position = new NotePosition (
                    this.configuration.getMidiEditChannel (), this.inspectionStep, mappedNote);
                if (this.getClip ().getStep (position).getState () == StepState.START)
                    this.getClip ().clearStep (position);
                this.selectedPitches.remove (Integer.valueOf (mappedNote));
                this.selectedVelocities.remove (Integer.valueOf (mappedNote));
                this.noteMemory.remove (Integer.valueOf (mappedNote));
            }
            return;
        }

        super.handleNoteArea (note, velocity);
    }


    /** {@inheritDoc} */
    @Override
    public void onGridNoteLongPress (final int note)
    {
        if (!this.isActive ())
            return;

        final int index = note - 36;
        if (index < 0 || index >= this.numColumns * this.numRows)
            return;

        this.surface.getButton (ButtonID.get (ButtonID.PAD1, index)).setConsumed ();
        final int y = index / this.numColumns;
        if (y < this.numRows - this.numSequencerRows)
            return;

        final int x = index % this.numColumns;
        this.inspectionStep = this.numColumns * (this.numRows - 1 - y) + x;
        this.selectedPitches.clear ();
        this.selectedVelocities.clear ();
        this.noteMemory.clear ();

        final INoteClip clip = this.getClip ();
        final NotePosition position = new NotePosition (
            this.configuration.getMidiEditChannel (), this.inspectionStep, 0);
        for (int pitch = 0; pitch < 128; pitch++)
        {
            position.setNote (pitch);
            if (clip.getStep (position).getState () == StepState.START)
            {
                this.selectedPitches.add (Integer.valueOf (pitch));
                final Integer velocity = Integer.valueOf ((int) Math.round (clip.getStep (position).getVelocity ()));
                this.selectedVelocities.put (Integer.valueOf (pitch), velocity);
                this.noteMemory.put (Integer.valueOf (pitch), velocity);
            }
        }
        if (this.selectedPitches.isEmpty ())
            this.inspectionStep = -1;
        else
            this.surface.getDisplay ().notify (
                this.selectedPitches.size () + " notes selected — tap a lower pad to remove it.");
    }


    /** {@inheritDoc} */
    @Override
    protected void handleSequencerArea (final int x, final int y, final int velocity)
    {
        if (velocity != 0)
            return;

        final INoteClip clip = this.getClip ();
        final int step = this.numColumns * (this.numRows - 1 - y) + x;
        final int channel = this.configuration.getMidiEditChannel ();

        if (this.handleSequencerAreaButtonCombinations (clip, channel, step))
            return;

        // The release following a long press is part of the inspection gesture,
        // not a request to insert the inspected chord back into its source step.
        if (step == this.inspectionStep)
            return;

        if (this.selectedPitches.isEmpty ())
        {
            this.inspectionStep = -1;
            super.handleSequencerArea (x, y, velocity);
            return;
        }

        final NotePosition position = new NotePosition (channel, step, 0);
        final boolean accent = this.configuration.isAccentActive ();
        for (final Integer pitch: this.selectedPitches)
        {
            position.setNote (pitch.intValue ());
            if (clip.getStep (position).getState () == StepState.OFF)
            {
                final Integer rememberedVelocity = this.selectedVelocities.get (pitch);
                final int noteVelocity = accent ? this.configuration.getFixedAccentValue ()
                    : rememberedVelocity == null ? DEFAULT_SELECTED_VELOCITY : rememberedVelocity.intValue ();
                clip.toggleStep (position, noteVelocity);
            }
        }
        this.inspectionStep = -1;
    }


    /** {@inheritDoc} */
    @Override
    protected boolean handleSequencerAreaButtonCombinations (
        final INoteClip clip, final int channel, final int step)
    {
        final NotePosition position = new NotePosition (channel, step, 0);

        // Preserve the upstream repeat gesture (Shift + step).
        if (this.surface.isShiftPressed ())
        {
            for (int pitch = 0; pitch < 128; pitch++)
            {
                position.setNote (pitch);
                if (clip.getStep (position).getState () == StepState.START)
                    this.handleSequencerAreaRepeatOperator (clip, position, 127, !this.surface.isSelectPressed ());
            }
            return true;
        }

        // Select + step adds the chord at that step to the persistent selection.
        if (this.surface.isSelectPressed ())
        {
            for (int pitch = 0; pitch < 128; pitch++)
            {
                position.setNote (pitch);
                if (clip.getStep (position).getState () == StepState.START)
                {
                    this.selectedPitches.add (Integer.valueOf (pitch));
                    final Integer velocity = Integer.valueOf ((int) Math.round (clip.getStep (position).getVelocity ()));
                    this.selectedVelocities.put (Integer.valueOf (pitch), velocity);
                    this.noteMemory.put (Integer.valueOf (pitch), velocity);
                }
            }
            this.inspectionStep = -1;
            return true;
        }

        // Duplicate + step merges the source chord into the target instead of
        // replacing notes that are already present at the destination.
        if (this.isButtonCombination (ButtonID.DUPLICATE))
        {
            if (this.copyStep < 0)
            {
                if (this.getStep (clip, step).getState () == StepState.START)
                    this.copyStep = step;
            }
            else if (this.copyStep != step)
            {
                final NotePosition source = new NotePosition (channel, this.copyStep, 0);
                for (int pitch = 0; pitch < 128; pitch++)
                {
                    source.setNote (pitch);
                    final IStepInfo info = clip.getStep (source);
                    if (info.getState () == StepState.START)
                    {
                        position.setNote (pitch);
                        if (clip.getStep (position).getState () == StepState.OFF)
                            clip.setStep (position, info);
                    }
                }
                this.copyStep = -1;
            }
            return true;
        }

        return super.handleSequencerAreaButtonCombinations (clip, channel, step);
    }


    /**
     * Keep persistent-selection velocities available to the inherited long-note
     * creation gesture even after the upstream temporary chord memory expires.
     *
     * @param clip The clip
     * @param notePosition The target note position
     * @return True if the inherited duration gesture handled the step
     */
    @Override
    protected boolean changeLengthOfNotes (final INoteClip clip, final NotePosition notePosition)
    {
        for (final Integer pitch: this.selectedPitches)
        {
            final Integer velocity = this.selectedVelocities.get (pitch);
            if (velocity != null)
                this.noteMemory.put (pitch, velocity);
        }
        return super.changeLengthOfNotes (clip, notePosition);
    }


    /** {@inheritDoc} */
    @Override
    protected String getGridColor (
        final boolean isKeyboardEnabled, final boolean isRecording,
        final de.mossgrabers.framework.daw.data.ITrack track, final int note)
    {
        final int mappedNote = this.keyManager.map (note);
        if (mappedNote >= 0 && this.selectedPitches.contains (Integer.valueOf (mappedNote)))
            return AbstractSequencerView.COLOR_STEP_SELECTED;
        if (this.keyManager.isKeyPressed (note))
            return isRecording ? AbstractPlayView.COLOR_RECORD : AbstractPlayView.COLOR_PLAY;
        return this.getPadColor (note, this.useDawColors ? track : null);
    }


    /** {@inheritDoc} */
    @Override
    protected String getStepColor (
        final IStepInfo stepInfo, final boolean hilite, final int step, final List<NotePosition> editNotes)
    {
        if (step == this.inspectionStep && stepInfo.getState () != StepState.OFF && !hilite)
            return AbstractSequencerView.COLOR_STEP_SELECTED;
        return super.getStepColor (stepInfo, hilite, step, editNotes);
    }


    /** {@inheritDoc} */
    @Override
    public void onOctaveDown (final ButtonEvent event)
    {
        super.onOctaveDown (event);
        if (event == ButtonEvent.DOWN && !this.surface.isShiftPressed () && !this.surface.isSelectPressed ())
            this.clearPersistentSelection ();
    }


    /** {@inheritDoc} */
    @Override
    public void onOctaveUp (final ButtonEvent event)
    {
        super.onOctaveUp (event);
        if (event == ButtonEvent.DOWN && !this.surface.isShiftPressed () && !this.surface.isSelectPressed ())
            this.clearPersistentSelection ();
    }


    private void clearPersistentSelection ()
    {
        this.selectedPitches.clear ();
        this.selectedVelocities.clear ();
        this.noteMemory.clear ();
        this.inspectionStep = -1;
    }
}
