package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.daw.midi.IMidiOutput;

/**
 * Push 1 visual-output diff adapter. It suppresses only unchanged pad LED states
 * and unchanged four-line LCD frames. Musical/critical MIDI and non-display SysEx
 * pass through immediately and unchanged.
 */
public final class Push1VisualDiffMidiOutput implements IMidiOutput
{
    private final IMidiOutput delegate;
    private final int [][] padStates = new int [3][64];
    private final String [] displayRows = new String [4];
    // Independent locks ensure a slow LCD transfer cannot hold up pad LEDs,
    // and one pad/row cannot hold up unrelated visual state.
    private final Object [][] padLocks = new Object [3][64];
    private final Object [] displayLocks = new Object [4];

    public Push1VisualDiffMidiOutput (final IMidiOutput delegate)
    {
        if (delegate == null)
            throw new IllegalArgumentException ("MIDI output delegate is required");
        this.delegate = delegate;
        for (int channel = 0; channel < this.padLocks.length; channel++)
            for (int note = 0; note < this.padLocks[channel].length; note++)
            {
                this.padLocks[channel][note] = new Object ();
                this.padStates[channel][note] = -1;
            }
        for (int row = 0; row < this.displayLocks.length; row++)
            this.displayLocks[row] = new Object ();
    }

    /** Invalidate the visual cache after a device reconnect or full device reset. */
    public void resetVisualState ()
    {
        for (int channel = 0; channel < this.padLocks.length; channel++)
            for (int note = 0; note < this.padLocks[channel].length; note++)
                synchronized (this.padLocks[channel][note])
                {
                    this.padStates[channel][note] = -1;
                }
        for (int row = 0; row < this.displayLocks.length; row++)
            synchronized (this.displayLocks[row])
            {
                this.displayRows[row] = null;
            }
    }

    @Override public void sendCC (int cc, int value) { this.delegate.sendCC (cc, value); }
    @Override public void sendCCEx (int channel, int cc, int value) { this.delegate.sendCCEx (channel, cc, value); }
    @Override public void sendNote (int note, int velocity) { this.sendNoteEx (0, note, velocity); }

    @Override
    public void sendNoteEx (final int channel, final int note, final int velocity)
    {
        final int channelIndex = channel == 0 ? 0 : channel == 10 ? 1 : channel == 14 ? 2 : -1;
        final int padIndex = note - 36;
        if (channelIndex >= 0 && padIndex >= 0 && padIndex < 64)
        {
            synchronized (this.padLocks[channelIndex][padIndex])
            {
                if (this.padStates[channelIndex][padIndex] == velocity)
                    return;
                // Keep ordering for this LED only; no LCD or other-pad lock is held.
                this.delegate.sendNoteEx (channel, note, velocity);
                this.padStates[channelIndex][padIndex] = velocity;
            }
            return;
        }
        this.delegate.sendNoteEx (channel, note, velocity);
    }

    @Override public void sendPolyphonicAftertouch (int data1, int data2) { this.delegate.sendPolyphonicAftertouch (data1, data2); }
    @Override public void sendPolyphonicAftertouch (int channel, int data1, int data2) { this.delegate.sendPolyphonicAftertouch (channel, data1, data2); }
    @Override public void sendChannelAftertouch (int data1, int data2) { this.delegate.sendChannelAftertouch (data1, data2); }
    @Override public void sendChannelAftertouch (int channel, int data1, int data2) { this.delegate.sendChannelAftertouch (channel, data1, data2); }
    @Override public void sendPitchbend (int data1, int data2) { this.delegate.sendPitchbend (data1, data2); }
    @Override public void sendPitchbend (int channel, int data1, int data2) { this.delegate.sendPitchbend (channel, data1, data2); }
    @Override public void sendProgramChange (int bankMSB, int bankLSB, int value) { this.delegate.sendProgramChange (bankMSB, bankLSB, value); }
    @Override public void sendProgramChange (int channel, int bankMSB, int bankLSB, int value) { this.delegate.sendProgramChange (channel, bankMSB, bankLSB, value); }
    @Override public void sendSysex (byte [] data) { this.delegate.sendSysex (data); }

    @Override
    public void sendSysex (final String data)
    {
        final int row = displayRow (data);
        if (row >= 0)
        {
            synchronized (this.displayLocks[row])
            {
                if (data.equals (this.displayRows[row]))
                    return;
                // Keep row ordering and retry on exception, independently of pad locks.
                this.delegate.sendSysex (data);
                this.displayRows[row] = data;
            }
            return;
        }
        this.delegate.sendSysex (data);
    }

    private static int displayRow (final String data)
    {
        if (data == null || data.length () < 23 || !data.startsWith ("F0 47 7F 15 "))
            return -1;
        final String prefix = data.substring (0, 14);
        switch (prefix)
        {
            case "F0 47 7F 15 18": return 0;
            case "F0 47 7F 15 19": return 1;
            case "F0 47 7F 15 1A": return 2;
            case "F0 47 7F 15 1B": return 3;
            default: return -1;
        }
    }
}
