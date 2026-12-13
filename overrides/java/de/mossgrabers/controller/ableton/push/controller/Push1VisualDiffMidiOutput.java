package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.daw.midi.IMidiOutput;

import java.util.HashMap;
import java.util.Map;

/**
 * Push 1 visual-output diff adapter. It suppresses only unchanged pad LED states
 * and unchanged four-line LCD frames. All musical/critical MIDI and all non-display
 * SysEx commands pass through immediately and unchanged.
 */
public final class Push1VisualDiffMidiOutput implements IMidiOutput
{
    private final IMidiOutput delegate;
    private final Map<Integer, Integer> padStates = new HashMap<> ();
    private final Map<Integer, String> displayRows = new HashMap<> ();

    public Push1VisualDiffMidiOutput (final IMidiOutput delegate)
    {
        if (delegate == null)
            throw new IllegalArgumentException ("MIDI output delegate is required");
        this.delegate = delegate;
    }

    /** Invalidate the visual cache after a device reconnect or full device reset. */
    public synchronized void resetVisualState ()
    {
        this.padStates.clear ();
        this.displayRows.clear ();
    }

    @Override public void sendCC (int cc, int value) { this.delegate.sendCC (cc, value); }
    @Override public void sendCCEx (int channel, int cc, int value) { this.delegate.sendCCEx (channel, cc, value); }
    @Override public void sendNote (int note, int velocity) { this.sendNoteEx (0, note, velocity); }

    @Override
    public synchronized void sendNoteEx (final int channel, final int note, final int velocity)
    {
        if (note >= 36 && note <= 99 && (channel == 0 || channel == 10 || channel == 14))
        {
            final int key = channel * 128 + note;
            final Integer previous = this.padStates.get (key);
            if (previous != null && previous.intValue () == velocity)
                return;
            this.padStates.put (key, Integer.valueOf (velocity));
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
            final String previous = this.displayRows.get (row);
            if (data.equals (previous))
                return;
            this.displayRows.put (row, data);
        }
        this.delegate.sendSysex (data);
    }

    @Override public void configureMPE (int zone, int numberOfChannels) { this.delegate.configureMPE (zone, numberOfChannels); }
    @Override public void sendMPEPitchbendRange (int zone, int range) { this.delegate.sendMPEPitchbendRange (zone, range); }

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
