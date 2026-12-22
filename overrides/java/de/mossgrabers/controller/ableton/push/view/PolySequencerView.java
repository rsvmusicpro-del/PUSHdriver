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
import de.mossgrabers.framework.controller.hardware.ButtonEventHandler;
import de.mossgrabers.framework.utils.ButtonEvent;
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

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;


/**
 * The Poly Sequencer view.
 *
 * @author J&uuml;rgen Mo&szlig;graber
 */
public class PolySequencerView extends AbstractPolySequencerView<PushControlSurface, PushConfiguration>
{
    /** The feature-local Push 1 Poly Sequencer engine. */
    private final PolySequencerEngine engine = new PolySequencerEngine ();
    private long noteMappingGeneration;
    private boolean selectHandlerRegistered;
    private final Set<Integer> suppressedNotePads = new HashSet<> ();
    private final Set<Integer> normalHeldPads = new HashSet<> ();

    /**
     * SELECT temporarily suppresses lower-grid MIDI note output so the pads
     * can edit the persistent note selection without sounding notes.
     */
    private final ButtonEventHandler selectEventHandler = event -> {
        if (!this.isActive ())
            return;
        this.noteMappingGeneration++;
        this.applyPolyNoteInputMapping (event == ButtonEvent.DOWN);
    };
    // The inherited Poly renderer aggregates 128 pitches for each visible
    // step. Reuse its tiny scratch objects instead of allocating them on every
    // refresh; getStep's result is consumed synchronously by the renderer.
    private final NotePosition aggregatePosition = new NotePosition ();
    private final DefaultStepInfo aggregateStep = new DefaultStepInfo ();

    @Override
    public void onActivate ()
    {
        this.ensureSelectHandlerRegistered ();
        super.onActivate ();
        this.engine.activate ();
        this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
    }

    @Override
    public void onDeactivate ()
    {
        this.unregisterSelectHandler ();
        this.noteMappingGeneration++;
        if (this.isActive ())
            this.clearEditNotes ();
        this.engine.deactivate ();
        // API 17 has no observer-unregister operation for the inherited
        // Poly view. Its observer is routed only while this view is active,
        // so discard any note state whose matching note-off may arrive while
        // another view owns the surface.
        this.keyManager.clearPressedKeys ();
        this.noteMemory.clear ();
        this.suppressedNotePads.clear ();
        this.normalHeldPads.clear ();
        this.copyStep = -1;
        this.lastPressedNoteTime = 0;
        super.onDeactivate ();
    }

    @Override
    public void updateControlSurface ()
    {
        this.ensureSelectHandlerRegistered ();
        super.updateControlSurface ();
    }


    @Override
    public void drawGrid ()
    {
        this.ensureSelectHandlerRegistered ();
        super.drawGrid ();
    }

    private void ensureSelectHandlerRegistered ()
    {
        if (this.selectHandlerRegistered)
            return;
        final IHwButton selectButton = this.surface.getButton (ButtonID.SELECT);
        if (selectButton == null)
            return;
        selectButton.addEventHandler (ButtonEvent.DOWN, this.selectEventHandler);
        selectButton.addEventHandler (ButtonEvent.UP, this.selectEventHandler);
        this.selectHandlerRegistered = true;
    }


    private void unregisterSelectHandler ()
    {
        if (!this.selectHandlerRegistered)
            return;
        final IHwButton selectButton = this.surface.getButton (ButtonID.SELECT);
        if (selectButton != null)
        {
            selectButton.removeEventHandler (ButtonEvent.DOWN, this.selectEventHandler);
            selectButton.removeEventHandler (ButtonEvent.UP, this.selectEventHandler);
        }
        this.selectHandlerRegistered = false;
    }


    @Override
    public void updateNoteMapping ()
    {
        final long generation = ++this.noteMappingGeneration;
        this.surface.scheduleTask (() -> {
            if (!this.isActive () || generation != this.noteMappingGeneration)
                return;
            this.ensureSelectHandlerRegistered ();
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
        }, 6);
    }


    private int [] createPolyNoteMatrix ()
    {
        final int [] matrix = this.scales.getNoteMatrix ();
        for (int i = this.scales.getStartNote () + this.sequencerSteps; i < this.scales.getEndNote (); i++)
            matrix[i] = -1;
        return matrix;
    }


    private void applyPolyNoteInputMapping (final boolean selectPressed)
    {
        this.ensureSelectHandlerRegistered ();
        final int [] matrix = this.createPolyNoteMatrix ();
        this.keyManager.setNoteMatrix (matrix);
        final int [] inputMatrix = matrix.clone ();
        final int startNote = this.scales.getStartNote ();
        final int endNote = Math.min (this.scales.getEndNote (), startNote + this.sequencerSteps);
        final boolean editMode = !this.getEditNotes ().isEmpty ();
        for (int note = startNote; note < endNote; note++)
        {
            final boolean block = selectPressed || editMode || this.suppressedNotePads.contains (Integer.valueOf (note));
            if (block && !this.normalHeldPads.contains (Integer.valueOf (note)))
                inputMatrix[note] = -1;
        }
        this.surface.setKeyTranslationTable (this.scales.translateMatrixToGrid (inputMatrix));
    }


    /**
     * Keep note selection until the user explicitly removes a pitch with
     * SELECT+pad or leaves Poly Sequencer. Normal note releases only stop
     * pressed-key feedback; they do not erase the programming selection.
     */
    @Override
    protected void handleNoteArea (final int note, final int velocity)
    {
        final int mappedNote = this.keyManager.map (note);
        if (mappedNote < 0)
            return;

        final Integer key = Integer.valueOf (mappedNote);
        if (velocity == 0 && this.normalHeldPads.remove (Integer.valueOf (note)))
        {
            this.keyManager.setAllKeysPressed (mappedNote, 0);
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
            return;
        }
        if (velocity == 0 && this.suppressedNotePads.remove (Integer.valueOf (note)))
        {
            this.keyManager.setAllKeysPressed (mappedNote, 0);
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
            return;
        }

        final List<NotePosition> editNotes = this.getEditNotes ();
        if (!editNotes.isEmpty ())
        {
            if (velocity > 0)
            {
                this.suppressedNotePads.add (Integer.valueOf (note));
                final INoteClip clip = this.getClip ();
                if (this.surface.isSelectPressed ())
                {
                    for (final NotePosition editNote: editNotes)
                    {
                        if (editNote.getNote () == mappedNote)
                        {
                            this.editNote (clip, editNote, false);
                            break;
                        }
                    }
                }
                else
                {
                    final List<NotePosition> remaining = new ArrayList<> (editNotes);
                    boolean removed = false;
                    for (final NotePosition editNote: editNotes)
                    {
                        if (editNote.getNote () == mappedNote)
                        {
                            clip.clearStep (editNote);
                            remaining.remove (editNote);
                            removed = true;
                        }
                    }
                    if (removed)
                    {
                        this.clearEditNotes ();
                        for (final NotePosition remainingNote: remaining)
                        {
                            if (clip.getStep (remainingNote).getState () == StepState.START)
                                this.editNote (clip, remainingNote, true);
                        }
                    }
                }
            }
            else
            {
                this.suppressedNotePads.remove (Integer.valueOf (note));
                this.keyManager.setAllKeysPressed (mappedNote, 0);
            }
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
            return;
        }

        if (this.surface.isSelectPressed ())
        {
            if (velocity > 0)
            {
                this.suppressedNotePads.add (Integer.valueOf (note));
                if (this.noteMemory.containsKey (key))
                    this.noteMemory.remove (key);
                else
                    this.noteMemory.put (key, Integer.valueOf (velocity));
            }
            else
            {
                this.suppressedNotePads.remove (Integer.valueOf (note));
                this.keyManager.setAllKeysPressed (mappedNote, 0);
            }
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
            return;
        }

        if (velocity > 0)
        {
            this.normalHeldPads.add (Integer.valueOf (note));
            this.keyManager.setAllKeysPressed (mappedNote, velocity);
            this.noteMemory.put (key, Integer.valueOf (velocity));
        }
        else
            this.keyManager.setAllKeysPressed (mappedNote, 0);
        this.applyPolyNoteInputMapping (false);
    }


    @Override
    protected void clearEditNotes ()
    {
        super.clearEditNotes ();
        if (this.isActive ())
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
    }


    @Override
    protected void handleSequencerArea (final int x, final int y, final int velocity)
    {
        if (velocity != 0 || !this.isActive ())
            return;

        if (!this.getEditNotes ().isEmpty ())
            this.clearEditNotes ();

        final INoteClip clip = this.getClip ();
        final int step = this.numColumns * (this.numRows - 1 - y) + x;
        if (this.handleSequencerAreaButtonCombinations (clip, this.configuration.getMidiEditChannel (), step))
        {
            this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
            return;
        }

        final NotePosition notePosition = new NotePosition (this.configuration.getMidiEditChannel (), step, 0);
        final boolean isAccentActive = this.configuration.isAccentActive ();
        boolean notesPresent = false;
        for (int row = 0; row < 128; row++)
        {
            final Integer noteKey = Integer.valueOf (row);
            if (!this.noteMemory.containsKey (noteKey))
                continue;

            notesPresent = true;
            notePosition.setNote (row);
            if (clip.getStep (notePosition).getState () == StepState.OFF)
            {
                final int noteVelocity = isAccentActive ? this.configuration.getFixedAccentValue () : this.noteMemory.get (noteKey).intValue ();
                clip.toggleStep (notePosition, noteVelocity);
            }
        }
        if (!notesPresent)
            this.surface.getDisplay ().notify ("Play some notes in the lower part first.");
        this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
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
        this.applyPolyNoteInputMapping (this.surface.isSelectPressed ());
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
            for (final NotePosition editNote: this.getEditNotes ())
            {
                if (editNote.getNote () == mappedNote)
                    return AbstractPlayView.COLOR_PLAY;
            }
            if (this.engine.isScaleFundamental (mappedNote, this.scales.getScaleOffset ()))
                return this.getPadColor (note, this.useDawColors ? track : null);
        }

        return super.getGridColor (isKeyboardEnabled, isRecording, track, note);
    }

}
