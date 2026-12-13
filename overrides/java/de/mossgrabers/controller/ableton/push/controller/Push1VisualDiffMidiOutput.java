package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.daw.midi.IMidiOutput;

/**
 * Push 1 visual-output diff adapter. It suppresses only unchanged pad LED states
 * and unchanged four-line LCD frames. All musical/critical MIDI and all non-display
 * SysEx commands pass through immediately and unchanged.
 */
public final class Push1VisualDiffMidiOutput implements IMidiOutput
{
    private final IMidiOutput delegate;
    // Fixed-size state tables avoid boxing/hash allocation in the visual hot path.
    // -1 marks an LED state that has not yet been sent since startup/reset.
    private final int [][] padStates = new int [3][64];
    private final String [] displayRows = new String [4];

    public Push1VisualDiffMidiOutput (final IMidiOutput delegate)
    {
        if (delegate == null)
            throw new IllegalArgumentException ("MIDI output delegate is required");
        this.delegate = delegate;
        this.resetVisualState ();
    }

    /** Invalidate the visual cache after a device reconnect or full device reset. */
    public synchronized void resetVisualState ()
    {
        for (final int [] channel: this.padStates)
            java.util.Arrays.fill (channel, -1);
        java.util.Arrays.fill (this.displayRows, null);
    }

    @Override public void sendCC (int cc, int value) { this.delegate.sendCC (cc, value); }
    @Override public void sendCCEx (int channel, int cc, int value) { this.delegate.sendCCEx (channel, cc, value); }
    @Override public void sendNote (int note, int velocity) { this.sendNoteEx (0, note, velocity); }

    @Override
    public synchronized void sendNoteEx (final int channel, final int note, final int velocity)
    {
        final int channelIndex = channel == 0 ? 0 : channel == 10 ? 1 : channel == 14 ? 2 : -1;
        final int padIndex = note - 36;
        if (channelIndex >= 0 && padIndex >= 0 && padIndex < 64)
        {
            if (this.padStates[channelIndex][padIndex] == velocity)
                return;
            // Update only after the transport accepts the message. If it throws,
            // the next refresh will retry rather than treating it as delivered.
            this.delegate.sendNoteEx (channel, note, velocity);
            this.padStates[channelIndex][padIndex] = velocity;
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
    public synchronized void sendSysex (final String data)
    {
        final int row = displayRow (data);
        if (row >= 0)
        {
            if (data.equals (this.displayRows[row]))
                return;
            this.delegate.sendSysex (data);
            // Cache only successfully dispatched display frames.
            this.displayRows[row] = data;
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
