// Written by Jürgen Moßgraber - mossgrabers.de
// (c) 2017-2023
// Licensed under LGPLv3 - http://www.gnu.org/licenses/lgpl-3.0.txt

package de.mossgrabers.bitwig.framework.daw;

import de.mossgrabers.bitwig.framework.daw.data.Util;
import de.mossgrabers.framework.controller.color.ColorEx;
import de.mossgrabers.framework.controller.valuechanger.IValueChanger;
import de.mossgrabers.framework.daw.IHost;
import de.mossgrabers.framework.daw.clip.INoteClip;
import de.mossgrabers.framework.daw.clip.IStepInfo;
import de.mossgrabers.framework.daw.clip.NoteOccurrenceType;
import de.mossgrabers.framework.daw.clip.NotePosition;
import de.mossgrabers.framework.daw.clip.StepState;
import de.mossgrabers.framework.daw.constants.Resolution;
import de.mossgrabers.framework.daw.constants.TransportConstants;
import de.mossgrabers.framework.daw.data.empty.EmptyStepInfo;

import com.bitwig.extension.controller.api.BooleanValue;
import com.bitwig.extension.controller.api.Clip;
import com.bitwig.extension.controller.api.CursorTrack;
import com.bitwig.extension.controller.api.NoteOccurrence;
import com.bitwig.extension.controller.api.NoteStep;
import com.bitwig.extension.controller.api.PinnableCursorClip;
import com.bitwig.extension.controller.api.SettableColorValue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;


/**
 * Proxy to the Bitwig Cursor clip.
 *
 * @author J&uuml;rgen Mo&szlig;graber
 */
public class CursorClipImpl implements INoteClip
{
    private final IHost              host;
    private final IValueChanger      valueChanger;
    private final int                numSteps;
    private final int                numRows;

    private final IStepInfo [] [] [] launcherData;
    private final Clip              clip;
    private final PinnableCursorClip pinnableClip;
    private final CursorTrack          identityTrack;
    private final PinnableCursorClip identityClip;
    private BooleanValue              clipIdentityEquals;
    private long                      editGeneration;
    private boolean                   identityChangeInProgress;
    private boolean                   editGestureActive;
    private boolean                   editGestureInvalidated;
    private int                      editPage  = 0;
    private double                   stepLength;
    private final List<NotePosition> editSteps = new ArrayList<> ();


    /**
     * Constructor.
     *
     * @param host The host
     * @param cursorTrack The cursor track
     * @param valueChanger The value changer
     * @param numSteps The number of steps of the clip to monitor
     * @param numRows The number of note rows of the clip to monitor
     */
    public CursorClipImpl (final IHost host, final CursorTrack cursorTrack, final IValueChanger valueChanger, final int numSteps, final int numRows)
    {
        this (host, cursorTrack.createLauncherCursorClip (numSteps, numRows), valueChanger, numSteps, numRows);
    }


    /**
     * Constructor for a Bitwig clip cursor, including the selected Arranger clip.
     *
     * @param host The host
     * @param clip The API clip cursor
     * @param valueChanger The value changer
     * @param numSteps The number of steps of the clip to monitor
     * @param numRows The number of note rows of the clip to monitor
     */
    public CursorClipImpl (final IHost host, final Clip clip, final IValueChanger valueChanger, final int numSteps, final int numRows)
    {
        this (host, clip, valueChanger, numSteps, numRows, null, null);
    }


    /**
     * Constructor with an independent, pinnable cursor used to snapshot Arranger clip identity.
     *
     * @param host The host
     * @param clip The live Arranger clip cursor
     * @param valueChanger The value changer
     * @param numSteps The number of steps of the clip to monitor
     * @param numRows The number of note rows of the clip to monitor
     * @param identityTrack A separate cursor track used only for the identity snapshot
     * @param identityClip A separate cursor which can remain pinned to the clip at gesture start
     */
    public CursorClipImpl (final IHost host, final Clip clip, final IValueChanger valueChanger, final int numSteps, final int numRows, final CursorTrack identityTrack, final PinnableCursorClip identityClip)
    {
        this.host = host;
        this.valueChanger = valueChanger;
        this.clip = clip;
        this.pinnableClip = clip instanceof PinnableCursorClip ? (PinnableCursorClip) clip : null;
        this.identityTrack = identityTrack;
        this.identityClip = identityClip;

        this.numSteps = numSteps;
        this.numRows = numRows;
        this.stepLength = 1.0 / 4.0; // 16th

        this.launcherData = new IStepInfo [16] [this.numSteps] [];

        this.clip.addNoteStepObserver (this::handleStepData);

        this.clip.exists ().markInterested ();
        this.clip.playingStep ().markInterested ();
        this.clip.getPlayStart ().markInterested ();
        this.clip.getPlayStop ().markInterested ();
        this.clip.getLoopStart ().markInterested ();
        this.clip.getLoopLength ().markInterested ();
        this.clip.isLoopEnabled ().markInterested ();
        this.clip.getShuffle ().markInterested ();
        this.clip.getAccent ().markInterested ();
        this.clip.canScrollStepsBackwards ().markInterested ();
        this.clip.canScrollStepsForwards ().markInterested ();
        this.clip.color ().markInterested ();
        if (this.pinnableClip != null)
            this.pinnableClip.isPinned ().markInterested ();

        this.clip.getTrack ().canHoldNoteData ().markInterested ();

        // Create the equality observer during extension initialization. The
        // cursor proxies are host resources and must not be created lazily from
        // a Push MIDI callback.
        if (this.identityClip != null)
        {
            this.clipIdentityEquals = this.clip.createEqualsValue (this.identityClip);
            this.clipIdentityEquals.markInterested ();
            this.clipIdentityEquals.addValueObserver (this::handleClipIdentityChanged);
        }
    }


    /** {@inheritDoc} */
    @Override
    public void enableObservers (final boolean enable)
    {
        Util.setIsSubscribed (this.clip.exists (), enable);
        Util.setIsSubscribed (this.clip.playingStep (), enable);
        Util.setIsSubscribed (this.clip.getPlayStart (), enable);
        Util.setIsSubscribed (this.clip.getPlayStop (), enable);
        Util.setIsSubscribed (this.clip.getLoopStart (), enable);
        Util.setIsSubscribed (this.clip.getLoopLength (), enable);
        Util.setIsSubscribed (this.clip.isLoopEnabled (), enable);
        Util.setIsSubscribed (this.clip.getShuffle (), enable);
        Util.setIsSubscribed (this.clip.getAccent (), enable);
        Util.setIsSubscribed (this.clip.canScrollStepsBackwards (), enable);
        Util.setIsSubscribed (this.clip.canScrollStepsForwards (), enable);
        Util.setIsSubscribed (this.clip.color (), enable);
        if (this.pinnableClip != null)
            Util.setIsSubscribed (this.pinnableClip.isPinned (), enable);

        Util.setIsSubscribed (this.clip.getTrack ().canHoldNoteData (), enable);
    }


    /** {@inheritDoc} */
    @Override
    public boolean doesExist ()
    {
        return this.getClip ().exists ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setColor (final ColorEx color)
    {
        this.getClip ().color ().set ((float) color.getRed (), (float) color.getGreen (), (float) color.getBlue ());
    }


    /** {@inheritDoc} */
    @Override
    public ColorEx getColor ()
    {
        final SettableColorValue color = this.getClip ().color ();
        return new ColorEx (color.red (), color.green (), color.blue ());
    }


    /** {@inheritDoc} */
    @Override
    public boolean isPinned ()
    {
        return this.pinnableClip != null && this.pinnableClip.isPinned ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void togglePinned ()
    {
        if (this.pinnableClip != null)
            this.pinnableClip.isPinned ().toggle ();
    }


    /** {@inheritDoc} */
    @Override
    public void setPinned (final boolean isPinned)
    {
        if (this.pinnableClip != null)
            this.pinnableClip.isPinned ().set (isPinned);
    }


    /** {@inheritDoc} */
    @Override
    public double getPlayStart ()
    {
        return this.getClip ().getPlayStart ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setPlayStart (final double start)
    {
        this.getClip ().getPlayStart ().set (start);
    }


    /** {@inheritDoc} */
    @Override
    public void changePlayStart (final int control, final boolean slow)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        final double frac = slow ? TransportConstants.INC_FRACTION_TIME_SLOW : TransportConstants.INC_FRACTION_TIME;
        this.getClip ().getPlayStart ().inc (increase ? frac : -frac);
    }


    /** {@inheritDoc} */
    @Override
    public double getPlayEnd ()
    {
        return this.getClip ().getPlayStop ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setPlayEnd (final double end)
    {
        this.getClip ().getPlayStop ().set (end);
    }


    /** {@inheritDoc} */
    @Override
    public void changePlayEnd (final int control, final boolean slow)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        final double frac = slow ? TransportConstants.INC_FRACTION_TIME_SLOW : TransportConstants.INC_FRACTION_TIME;
        this.getClip ().getPlayStop ().inc (increase ? frac : -frac);
    }


    /** {@inheritDoc} */
    @Override
    public void setPlayRange (final double start, final double end)
    {
        // Need to distinguish if we move left or right since the start and
        // end cannot be the same value
        if (this.getPlayStart () < start)
        {
            this.setPlayEnd (end);
            this.setPlayStart (start);
        }
        else
        {
            this.setPlayStart (start);
            this.setPlayEnd (end);
        }
    }


    /** {@inheritDoc} */
    @Override
    public double getLoopStart ()
    {
        return this.getClip ().getLoopStart ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setLoopStart (final double start)
    {
        this.getClip ().getLoopStart ().set (start);
    }


    /** {@inheritDoc} */
    @Override
    public void changeLoopStart (final int control, final boolean slow)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        final double frac = slow ? TransportConstants.INC_FRACTION_TIME_SLOW : TransportConstants.INC_FRACTION_TIME;
        this.getClip ().getLoopStart ().inc (increase ? frac : -frac);
    }


    /** {@inheritDoc} */
    @Override
    public double getLoopLength ()
    {
        return this.getClip ().getLoopLength ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setLoopLength (final double length)
    {
        this.getClip ().getLoopLength ().set (length);
    }


    /** {@inheritDoc} */
    @Override
    public void changeLoopLength (final int control, final boolean slow)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        final double frac = slow ? TransportConstants.INC_FRACTION_TIME_SLOW : TransportConstants.INC_FRACTION_TIME;
        this.getClip ().getLoopLength ().inc (increase ? frac : -frac);
    }


    /** {@inheritDoc} */
    @Override
    public boolean isLoopEnabled ()
    {
        return this.getClip ().isLoopEnabled ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setLoopEnabled (final boolean enable)
    {
        this.getClip ().isLoopEnabled ().set (enable);
    }


    /** {@inheritDoc} */
    @Override
    public boolean isShuffleEnabled ()
    {
        return this.getClip ().getShuffle ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setShuffleEnabled (final boolean enable)
    {
        this.getClip ().getShuffle ().set (enable);
    }


    /** {@inheritDoc} */
    @Override
    public String getFormattedAccent ()
    {
        return Math.round (this.getAccent () * 200 - 100) + "%";
    }


    /** {@inheritDoc} */
    @Override
    public double getAccent ()
    {
        return this.getClip ().getAccent ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void resetAccent ()
    {
        this.getClip ().getAccent ().setImmediately (0.5);
    }


    /** {@inheritDoc} */
    @Override
    public void changeAccent (final int control, final boolean slow)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        final double frac = slow ? TransportConstants.INC_FRACTION_ACCENT_SLOW : TransportConstants.INC_FRACTION_ACCENT;
        this.getClip ().getAccent ().inc (increase ? frac : -frac);
    }


    /** {@inheritDoc} */
    @Override
    public int getNumSteps ()
    {
        return this.numSteps;
    }


    /** {@inheritDoc} */
    @Override
    public int getNumRows ()
    {
        return this.numRows;
    }


    /** {@inheritDoc} */
    @Override
    public int getCurrentStep ()
    {
        return this.getClip ().playingStep ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void setStepLength (final double length)
    {
        this.stepLength = length;
        this.clip.setStepSize (length);
    }


    /** {@inheritDoc} */
    @Override
    public double getStepLength ()
    {
        return this.stepLength;
    }


    /** {@inheritDoc} */
    @Override
    public IStepInfo getStep (final NotePosition notePosition)
    {
        final IStepInfo [] [] [] stepInfos = this.getStepInfos ();
        final int channel = notePosition.getChannel ();
        final int step = notePosition.getStep ();
        final int row = notePosition.getNote ();
        try
        {
            if (stepInfos[channel][step] == null || stepInfos[channel][step][row] == null)
                return EmptyStepInfo.INSTANCE;
            return stepInfos[channel][step][row];
        }
        catch (final ArrayIndexOutOfBoundsException ex)
        {
            this.host.error ("Illegal index accessing step info array.", ex);
            return EmptyStepInfo.INSTANCE;
        }
    }


    /** {@inheritDoc} */
    @Override
    public void toggleStep (final NotePosition notePosition, final int velocity)
    {
        if (this.canEditNoteData ())
            this.getClip ().toggleStep (notePosition.getChannel (), notePosition.getStep (), notePosition.getNote (), velocity);
    }


    /** {@inheritDoc} */
    @Override
    public void setStep (final NotePosition notePosition, final int velocity, final double duration)
    {
        if (this.canEditNoteData ())
            this.getClip ().setStep (notePosition.getChannel (), notePosition.getStep (), notePosition.getNote (), velocity, duration);
    }


    /** {@inheritDoc} */
    @Override
    public void setStep (final NotePosition notePosition, final IStepInfo noteStep)
    {
        if (!this.canEditNoteData ())
            return;
        final NotePosition destinationPosition = new NotePosition (notePosition);
        final IStepInfo noteStepCopy = noteStep.createCopy ();

        this.setStep (destinationPosition, (int) (noteStepCopy.getVelocity () * 127), noteStepCopy.getDuration ());
        this.host.scheduleTask ( () -> {

            this.updateStepVelocity (destinationPosition, noteStepCopy.getVelocity ());
            this.updateStepGain (destinationPosition, noteStepCopy.getGain ());
            this.updateStepPan (destinationPosition, noteStepCopy.getPan ());
            this.updateStepPressure (destinationPosition, noteStepCopy.getPressure ());
            this.updateStepReleaseVelocity (destinationPosition, noteStepCopy.getReleaseVelocity ());
            this.updateStepTimbre (destinationPosition, noteStepCopy.getTimbre ());
            this.updateStepTranspose (destinationPosition, noteStepCopy.getTranspose ());

        }, 100);
    }


    /** {@inheritDoc} */
    @Override
    public void clearStep (final NotePosition notePosition)
    {
        if (this.canEditNoteData ())
            this.getClip ().clearStep (notePosition.getChannel (), notePosition.getStep (), notePosition.getNote ());
    }


    /** {@inheritDoc} */
    @Override
    public void moveStepY (final NotePosition notePosition, final int newRow)
    {
        if (!this.canEditNoteData ())
            return;
        final int row = notePosition.getNote ();
        this.getClip ().moveStep (notePosition.getChannel (), notePosition.getStep (), row, 0, newRow - row);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepMuteState (final NotePosition notePosition, final int control)
    {
        final boolean increase = this.valueChanger.isIncrease (control);
        this.updateStepMuteState (notePosition, increase);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepMuteState (final NotePosition notePosition, final boolean isMuted)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setMuted (isMuted);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setIsMuted (isMuted);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepDuration (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final boolean increase = this.valueChanger.isIncrease (control);
        final double res = Resolution.RES_1_32.getValue ();
        this.updateStepDuration (notePosition, Math.max (0, info.getDuration () + (increase ? res : -res)));
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepDuration (final NotePosition notePosition, final double duration)
    {
        if (!this.canEditNoteData ())
            return;
        final double d = Math.max (0, duration);
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setDuration (d);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setDuration (d);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepVelocity (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double normalizedValue = this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        final double velocity = info.getVelocity () + normalizedValue;
        this.updateStepVelocity (notePosition, velocity);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepVelocity (final NotePosition notePosition, final double velocity)
    {
        if (!this.canEditNoteData ())
            return;
        final double v = Math.min (1.0, Math.max (0, velocity));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setVelocity (v);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setVelocity (v);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepVelocitySpread (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double velocitySpread = info.getVelocitySpread () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepVelocitySpread (notePosition, velocitySpread);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepVelocitySpread (final NotePosition notePosition, final double velocitySpread)
    {
        if (!this.canEditNoteData ())
            return;
        final double v = Math.min (1.0, Math.max (0, velocitySpread));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setVelocitySpread (v);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setVelocitySpread (v);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepReleaseVelocity (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double velocity = info.getReleaseVelocity () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepReleaseVelocity (notePosition, velocity);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepReleaseVelocity (final NotePosition notePosition, final double releaseVelocity)
    {
        if (!this.canEditNoteData ())
            return;
        final double rv = Math.min (1.0, Math.max (0, releaseVelocity));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setReleaseVelocity (rv);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setReleaseVelocity (rv);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepPressure (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double pressure = info.getPressure () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepPressure (notePosition, pressure);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepPressure (final NotePosition notePosition, final double pressure)
    {
        if (!this.canEditNoteData ())
            return;
        final double p = Math.min (1.0, Math.max (0, pressure));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setPressure (p);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setPressure (p);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepTimbre (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double timbre = info.getTimbre () + 2.0 * this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepTimbre (notePosition, timbre);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepTimbre (final NotePosition notePosition, final double timbre)
    {
        if (!this.canEditNoteData ())
            return;
        final double t = Math.min (1.0, Math.max (-1.0, timbre));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setTimbre (t);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setTimbre (t);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepPan (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double pan = info.getPan () + 2.0 * this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepPan (notePosition, pan);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepPan (final NotePosition notePosition, final double pan)
    {
        if (!this.canEditNoteData ())
            return;
        final double p = Math.min (1.0, Math.max (-1.0, pan));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setPan (p);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setPan (p);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepTranspose (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double transpose = info.getTranspose () + this.valueChanger.calcSteppedKnobChange (control) / 10.0;
        this.updateStepTranspose (notePosition, transpose);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepTranspose (final NotePosition notePosition, final double transpose)
    {
        if (!this.canEditNoteData ())
            return;
        final double t = Math.min (24.0, Math.max (-24.0, transpose));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setTranspose (t);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setTranspose (t);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepGain (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double gain = info.getGain () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepGain (notePosition, gain);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepGain (final NotePosition notePosition, final double gain)
    {
        if (!this.canEditNoteData ())
            return;
        final double g = Math.min (1.0, Math.max (0, gain));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setGain (g);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setGain (g);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepIsChanceEnabled (final NotePosition notePosition, final boolean isEnabled)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setIsChanceEnabled (isEnabled);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setIsChanceEnabled (isEnabled);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepChance (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double chance = info.getChance () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepChance (notePosition, chance);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepChance (final NotePosition notePosition, final double chance)
    {
        if (!this.canEditNoteData ())
            return;
        final double c = Math.min (1.0, Math.max (0, chance));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setChance (c);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setChance (c);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepIsOccurrenceEnabled (final NotePosition notePosition, final boolean isEnabled)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setIsOccurrenceEnabled (isEnabled);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setIsOccurrenceEnabled (isEnabled);
    }


    /** {@inheritDoc} */
    @Override
    public void setStepPrevNextOccurrence (final NotePosition notePosition, final boolean increase)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        final NoteOccurrenceType occurrenceType = stepInfo.getOccurrence ();
        final List<NoteOccurrenceType> types = Arrays.asList (NoteOccurrenceType.values ());
        final int typeIndex = Math.max (0, types.indexOf (occurrenceType));
        final int newIndex = Math.max (0, Math.min (types.size () - 1, typeIndex + (increase ? 1 : -1)));
        final NoteOccurrenceType newType = types.get (newIndex);
        stepInfo.setOccurrence (newType);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setOccurrence (NoteOccurrence.valueOf (newType.name ()));
    }


    /** {@inheritDoc} */
    @Override
    public void setStepOccurrence (final NotePosition notePosition, final NoteOccurrenceType occurrence)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setOccurrence (occurrence);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setOccurrence (NoteOccurrence.valueOf (occurrence.name ()));
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepIsRecurrenceEnabled (final NotePosition notePosition, final boolean isEnabled)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setIsRecurrenceEnabled (isEnabled);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setIsRecurrenceEnabled (isEnabled);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepRecurrenceLength (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final int recurrenceLength = info.getRecurrenceLength () + (this.valueChanger.isIncrease (control) ? 1 : -1);
        this.updateStepRecurrenceLength (notePosition, Math.min (8, Math.max (1, recurrenceLength)));
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRecurrenceLength (final NotePosition notePosition, final int recurrenceLength)
    {
        if (!this.canEditNoteData ())
            return;
        final int rl = Math.min (8, Math.max (1, recurrenceLength));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRecurrenceLength (rl);
        if (this.editSteps.isEmpty ())
        {
            final NoteStep noteStep = this.getNoteStep (notePosition);
            noteStep.setRecurrence (rl, noteStep.recurrenceMask ());
        }
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRecurrenceMask (final NotePosition notePosition, final int mask)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRecurrenceMask (mask);
        if (this.editSteps.isEmpty ())
        {
            final NoteStep noteStep = this.getNoteStep (notePosition);
            noteStep.setRecurrence (noteStep.recurrenceLength (), mask);
        }
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepIsRepeatEnabled (final NotePosition notePosition, final boolean isEnabled)
    {
        if (!this.canEditNoteData ())
            return;
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setIsRepeatEnabled (isEnabled);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setIsRepeatEnabled (isEnabled);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepRepeatCount (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final int repeatCount = info.getRepeatCount () + (this.valueChanger.isIncrease (control) ? 1 : -1);
        this.updateStepRepeatCount (notePosition, repeatCount);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRepeatCount (final NotePosition notePosition, final int value)
    {
        if (!this.canEditNoteData ())
            return;
        final int v = Math.min (127, Math.max (-127, value));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRepeatCount (v);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setRepeatCount (v);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepRepeatCurve (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double repeatCurve = info.getRepeatCurve () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepRepeatCurve (notePosition, repeatCurve);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRepeatCurve (final NotePosition notePosition, final double value)
    {
        if (!this.canEditNoteData ())
            return;
        final double v = Math.min (1.0, Math.max (-1.0, value));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRepeatCurve (v);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setRepeatCurve (v);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepRepeatVelocityCurve (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double velocityCurve = info.getRepeatVelocityCurve () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepRepeatVelocityCurve (notePosition, velocityCurve);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRepeatVelocityCurve (final NotePosition notePosition, final double velocityCurve)
    {
        if (!this.canEditNoteData ())
            return;
        final double vc = Math.min (1.0, Math.max (-1.0, velocityCurve));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRepeatVelocityCurve (vc);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setRepeatVelocityCurve (vc);
    }


    /** {@inheritDoc} */
    @Override
    public void changeStepRepeatVelocityEnd (final NotePosition notePosition, final int control)
    {
        final IStepInfo info = this.getStep (notePosition);
        final double velocityEnd = info.getRepeatVelocityEnd () + this.valueChanger.toNormalizedValue (this.valueChanger.calcKnobChange (control));
        this.updateStepRepeatVelocityEnd (notePosition, velocityEnd);
    }


    /** {@inheritDoc} */
    @Override
    public void updateStepRepeatVelocityEnd (final NotePosition notePosition, final double velocityEnd)
    {
        if (!this.canEditNoteData ())
            return;
        final double ve = Math.min (1.0, Math.max (-1.0, velocityEnd));
        final StepInfoImpl stepInfo = this.getUpdateableStep (notePosition);
        stepInfo.setRepeatVelocityEnd (ve);
        if (this.editSteps.isEmpty ())
            this.getNoteStep (notePosition).setRepeatVelocityEnd (ve);
    }


    /** {@inheritDoc} */
    @Override
    public void clearAll ()
    {
        if (this.canEditNoteData ())
            this.getClip ().clearSteps ();
    }


    /** {@inheritDoc} */
    @Override
    public void clearRow (final int channel, final int row)
    {
        if (this.canEditNoteData ())
            this.getClip ().clearStepsAtY (channel, row);
    }


    /** {@inheritDoc} */
    @Override
    public boolean hasRowData (final int channel, final int row)
    {
        final IStepInfo [] [] [] data = this.getStepInfos ();
        for (int step = 0; step < this.numSteps; step++)
        {
            if (data[channel] != null && data[channel][step] != null && data[channel][step][row] != null && data[channel][step][row].getState () != StepState.OFF)
                return true;
        }
        return false;
    }


    /** {@inheritDoc} */
    @Override
    public int getLowestRowWithData ()
    {
        int min = 128;
        for (int channel = 0; channel < 16; channel++)
        {
            final int lower = this.getLowestRowWithData (channel);
            if (lower >= 0 && lower < min)
                min = lower;
        }
        return min == 128 ? -1 : min;
    }


    /** {@inheritDoc} */
    @Override
    public int getHighestRowWithData ()
    {
        int max = -1;
        for (int channel = 0; channel < 16; channel++)
        {
            final int upper = this.getHighestRowWithData (channel);
            if (upper >= 0 && upper > max)
                max = upper;
        }
        return max;
    }


    /** {@inheritDoc} */
    @Override
    public int getLowestRowWithData (final int channel)
    {
        for (int row = 0; row < this.numRows; row++)
            if (this.hasRowData (channel, row))
                return row;
        return -1;
    }


    /** {@inheritDoc} */
    @Override
    public int getHighestRowWithData (final int channel)
    {
        for (int row = this.numRows - 1; row >= 0; row--)
            if (this.hasRowData (channel, row))
                return row;
        return -1;
    }


    /** {@inheritDoc} */
    @Override
    public int getHighestRow (final int channel, final int step)
    {
        for (int row = this.numRows - 1; row >= 0; row--)
        {
            final IStepInfo [] [] [] data = this.getStepInfos ();
            if (data[channel] != null && data[channel][step] != null && data[channel][step][row] != null && data[channel][step][row].getState () != StepState.OFF)
                return row;
        }
        return -1;
    }


    /** {@inheritDoc} */
    @Override
    public void scrollToPage (final int page)
    {
        if (page < 0 || !this.canEditNoteData ())
            return;
        this.getClip ().scrollToStep (page * this.numSteps);
        this.editPage = page;
    }


    /** {@inheritDoc} */
    @Override
    public int getEditPage ()
    {
        // Refresh the pinned identity before exposing a page number; a new
        // selected clip must not inherit the previous clip's page state.
        if (this.identityClip != null && this.getClip ().exists ().get ())
            this.hasCurrentClipIdentity ();
        if (!this.getClip ().canScrollStepsBackwards ().get ())
            this.editPage = 0;
        return this.editPage;
    }


    /** {@inheritDoc} */
    @Override
    public void scrollStepsPageBackwards ()
    {
        if (!this.canScrollStepsBackwards ())
            return;
        this.getClip ().scrollStepsPageBackwards ();
        this.editPage = Math.max (0, this.editPage - 1);
    }


    /** {@inheritDoc} */
    @Override
    public void scrollStepsPageForward ()
    {
        if (!this.canScrollStepsForwards ())
            return;
        this.getClip ().scrollStepsPageForward ();
        this.editPage++;
    }


    /** {@inheritDoc} */
    @Override
    public boolean canScrollStepsBackwards ()
    {
        return this.canEditNoteData () && this.getClip ().canScrollStepsBackwards ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public boolean canScrollStepsForwards ()
    {
        return this.canEditNoteData () && this.getClip ().canScrollStepsForwards ().get ();
    }


    /** {@inheritDoc} */
    @Override
    public void duplicate ()
    {
        if (this.canEditNoteData ())
            this.getClip ().duplicate ();
    }


    /** {@inheritDoc} */
    @Override
    public void duplicateContent ()
    {
        if (this.canEditNoteData ())
            this.getClip ().duplicateContent ();
    }


    /** {@inheritDoc} */
    @Override
    public void quantize (final double amount)
    {
        if (!this.canEditNoteData () || amount < 0.000001 || amount > 1)
            return;
        this.getClip ().quantize (amount);
    }


    /** {@inheritDoc} */
    @Override
    public void transpose (final int semitones)
    {
        if (!this.canEditNoteData ())
            return;
        this.getClip ().transpose (semitones);
    }


    /** {@inheritDoc} */
    @Override
    public void startEdit (final List<NotePosition> editSteps)
    {
        // Always terminate a previous gesture before validating the new
        // selection. Otherwise a rejected audio-track gesture could leave
        // deferred note writes alive for the next selected clip.
        this.stopEdit ();
        if (!this.canEditNoteData ())
            return;

        this.editGestureActive = true;
        this.editGestureInvalidated = false;
        this.editSteps.addAll (editSteps);
        final long generation = this.editGeneration;
        // The identity observer can clear editSteps while a callback is being
        // dispatched. Iterate a snapshot and stop as soon as the gesture is stale.
        for (final NotePosition step: new ArrayList<> (this.editSteps))
        {
            if (generation != this.editGeneration)
                break;
            this.delayedUpdate (step, generation);
        }
    }


    /** {@inheritDoc} */
    @Override
    public void stopEdit ()
    {
        // Flush only while the live Arranger cursor still identifies the clip
        // that owns this gesture. Advancing the generation makes every already
        // scheduled callback harmless, even if it runs after this method.
        final long generation = this.editGeneration;
        if (this.canEditNoteData () && generation == this.editGeneration)
        {
            // Use a snapshot because an identity change clears the live list.
            // Re-check the generation after each write so remaining A-gesture
            // steps can never be redirected to newly selected clip B.
            for (final NotePosition editStep: new ArrayList<> (this.editSteps))
            {
                if (generation != this.editGeneration)
                    break;
                this.sendClipData (editStep, generation);
                if (generation != this.editGeneration)
                    break;
            }
        }
        this.editGeneration++;
        this.editSteps.clear ();
        this.editGestureActive = false;
        this.editGestureInvalidated = false;
    }


    private void delayedUpdate (final NotePosition editStep, final long generation)
    {
        if (generation != this.editGeneration || this.editSteps.isEmpty ())
            return;
        if (!this.canEditNoteData () || generation != this.editGeneration)
        {
            if (generation == this.editGeneration)
            {
                if (this.editGestureActive)
                    this.editGestureInvalidated = true;
                this.editGeneration++;
                this.editSteps.clear ();
                this.clearStepCache ();
            }
            return;
        }
        this.sendClipData (editStep, generation);
        if (generation == this.editGeneration && !this.editSteps.isEmpty ())
            this.host.scheduleTask ( () -> this.delayedUpdate (new NotePosition (editStep.getChannel (), editStep.getStep (), editStep.getNote ()), generation), 100);
    }


    /**
     * Update the locally changed step data in Bitwig.
     *
     * @param notePosition The position of the note
     */
    private void sendClipData (final NotePosition notePosition, final long generation)
    {
        // Re-check the generation after canEditNoteData(): resolving a changed
        // identity may rebind the pinned cursor and make the new clip editable.
        // The stale gesture must still be rejected before the first API write.
        if (generation != this.editGeneration || !this.canEditNoteData () || generation != this.editGeneration)
            return;
        final NoteStep noteInfo = this.getNoteStep (notePosition);
        if (noteInfo == null || generation != this.editGeneration)
            return;

        final IStepInfo stepInfo = this.getStep (notePosition);
        if (generation != this.editGeneration)
            return;
        noteInfo.setIsMuted (stepInfo.isMuted ());
        noteInfo.setDuration (stepInfo.getDuration ());
        noteInfo.setVelocity (stepInfo.getVelocity ());
        noteInfo.setVelocitySpread (stepInfo.getVelocitySpread ());
        noteInfo.setReleaseVelocity (stepInfo.getReleaseVelocity ());
        noteInfo.setPressure (stepInfo.getPressure ());
        noteInfo.setTimbre (stepInfo.getTimbre ());
        noteInfo.setPan (stepInfo.getPan ());
        noteInfo.setTranspose (stepInfo.getTranspose ());
        noteInfo.setGain (stepInfo.getGain ());

        noteInfo.setIsChanceEnabled (stepInfo.isChanceEnabled ());
        noteInfo.setChance (stepInfo.getChance ());

        noteInfo.setIsOccurrenceEnabled (stepInfo.isOccurrenceEnabled ());
        noteInfo.setOccurrence (NoteOccurrence.valueOf (stepInfo.getOccurrence ().name ()));

        noteInfo.setIsRecurrenceEnabled (stepInfo.isRecurrenceEnabled ());
        final int recurrenceLength = Math.max (1, stepInfo.getRecurrenceLength ());
        noteInfo.setRecurrence (recurrenceLength, stepInfo.getRecurrenceMask ());

        noteInfo.setIsRepeatEnabled (stepInfo.isRepeatEnabled ());
        noteInfo.setRepeatCount (stepInfo.getRepeatCount ());
        noteInfo.setRepeatCurve (stepInfo.getRepeatCurve ());
        noteInfo.setRepeatVelocityCurve (stepInfo.getRepeatVelocityCurve ());
        noteInfo.setRepeatVelocityEnd (stepInfo.getRepeatVelocityEnd ());
    }


    /**
     * Update the step info with the incoming data from Bitwig if the note is not currently edited.
     *
     * @param noteStep The new data
     */
    private void handleStepData (final NoteStep noteStep)
    {
        if (!this.canReadNoteData ())
            return;

        final int channel = noteStep.channel ();
        final int step = noteStep.x ();
        final int note = noteStep.y ();

        for (final NotePosition editStep: this.editSteps)
        {
            // Is the note among the currently edited ones?
            if (editStep.getChannel () == channel && editStep.getStep () == step && editStep.getNote () == note)
                return;
        }

        this.getUpdateableStep (new NotePosition (channel, step, note)).updateData (noteStep);
    }


    /**
     * Get the step at the given position. If the position still contains the Empty Step Info object
     * an updatable one is created.
     *
     * @param notePosition The position of the note
     * @return The updatable step info
     */
    private StepInfoImpl getUpdateableStep (final NotePosition notePosition)
    {
        final int channel = notePosition.getChannel ();
        final int step = notePosition.getStep ();
        final int row = notePosition.getNote ();

        final IStepInfo [] [] [] stepInfos = this.getStepInfos ();
        synchronized (stepInfos)
        {
            try
            {
                // Lazily create an updatable object and keep it
                if (stepInfos[channel][step] == null)
                    stepInfos[channel][step] = new IStepInfo [this.numRows];
                if (row >= this.numRows)
                {
                    this.host.error ("Requested row (" + row + " is outside of the range of the number of rows (" + this.numRows + ").");
                    return new StepInfoImpl ();
                }
                if (stepInfos[channel][step][row] == null)
                    stepInfos[channel][step][row] = new StepInfoImpl ();
                return (StepInfoImpl) stepInfos[channel][step][row];
            }
            catch (final ArrayIndexOutOfBoundsException ex)
            {
                this.host.error ("Illegal index accessing step info array.", ex);
                return new StepInfoImpl ();
            }
        }
    }


    /**
     * Get the step at the given position.
     *
     * @param notePosition The position
     * @return The note step info
     */
    private NoteStep getNoteStep (final NotePosition notePosition)
    {
        if (!this.canEditNoteData ())
            return null;
        return this.getClip ().getStep (notePosition.getChannel (), notePosition.getStep (), notePosition.getNote ());
    }


    /**
     * Whether the selected clip still exists on a note-capable track.
     *
     * @return True if note data can safely be edited
     */
    private boolean canEditNoteData ()
    {
        return this.canReadNoteData () && !this.editGestureInvalidated;
    }


    /**
     * Whether the selected clip exists, still matches the pinned identity and
     * belongs to a note-capable track. Used for observer reads even while a
     * stale physical edit gesture is being rejected.
     *
     * @return True if note data can be read from the selected clip
     */
    private boolean canReadNoteData ()
    {
        return this.getClip ().exists ().get () && this.hasCurrentClipIdentity () && this.getClip ().getTrack ().canHoldNoteData ().get ();
    }


    /**
     * Check the live Arranger cursor against an independent cursor pinned to the
     * previously selected clip. Bitwig's ObjectProxy equality is the identity
     * check; track position or clip parameters are not unique identifiers.
     *
     * @return True if the live cursor still addresses the pinned clip
     */
    private boolean hasCurrentClipIdentity ()
    {
        if (this.identityClip == null)
            return true;

        if (this.clipIdentityEquals == null)
            return false;

        if (!this.clipIdentityEquals.get ())
            this.handleClipIdentityChanged (false);
        return this.clipIdentityEquals.get ();
    }


    private void bindIdentityToCurrentClip ()
    {
        if (!this.getClip ().exists ().get ())
            return;
        // The identity cursor has its own track so pinning it cannot change the
        // controller's live cursor track. Unpin both before following a newly
        // selected clip, then pin the track and clip to freeze that object.
        this.identityTrack.isPinned ().set (false);
        this.identityClip.isPinned ().set (false);
        this.identityClip.selectClip (this.getClip ());
        this.identityTrack.isPinned ().set (true);
        this.identityClip.isPinned ().set (true);
    }


    private void handleClipIdentityChanged (final boolean sameClip)
    {
        if (sameClip || this.identityChangeInProgress)
            return;

        this.identityChangeInProgress = true;
        try
        {
            // Cancel pending writes and discard all step data before rebinding
            // the identity cursor to the newly selected clip.
            if (this.editGestureActive)
                this.editGestureInvalidated = true;
            this.editGeneration++;
            this.editSteps.clear ();
            this.clearStepCache ();
            this.editPage = 0;
            this.bindIdentityToCurrentClip ();
        }
        finally
        {
            this.identityChangeInProgress = false;
        }
    }


    private void clearStepCache ()
    {
        for (final IStepInfo [] [] channel: this.launcherData)
            Arrays.fill (channel, null);
    }


    /**
     * Get the launcher or arranger clip. Depending on which is active.
     *
     * @return The clip
     */
    private Clip getClip ()
    {
        return this.clip;
    }


    /**
     * Get the launcher or arranger step information. Depending on which is active.
     *
     * @return The step information
     */
    private IStepInfo [] [] [] getStepInfos ()
    {
        // Refresh identity before exposing cached note data: a new selected clip
        // must never inherit note metadata from the previous clip.
        if (this.identityClip != null)
        {
            if (this.getClip ().exists ().get ())
                this.hasCurrentClipIdentity ();
            else
            {
                if (this.editGestureActive)
                    this.editGestureInvalidated = true;
                if (!this.editSteps.isEmpty ())
                    this.editGeneration++;
                this.editSteps.clear ();
                this.clearStepCache ();
                this.editPage = 0;
            }
        }
        return this.launcherData;
    }
}