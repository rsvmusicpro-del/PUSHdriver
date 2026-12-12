import de.mossgrabers.framework.daw.midi.AbstractMidiOutput;

/** Exhaustive boundary tests for MPE zone selection and atomic RPN output. */
public final class Push1MpeOutputTest
{
    private Push1MpeOutputTest () { }

    private static final class CaptureOutput extends AbstractMidiOutput
    {
        private final java.util.List<int []> messages = new java.util.ArrayList<> ();
        @Override protected void sendMidiShort (final int status, final int data1, final int data2)
        { this.messages.add (new int [] {status, data1, data2}); }
        @Override public void sendSysex (final byte [] data) { }
        @Override public void sendSysex (final String data) { }
    }

    public static void main (final String [] args)
    {
        final CaptureOutput output = new CaptureOutput ();
        final int [] zones = {AbstractMidiOutput.ZONE_1, AbstractMidiOutput.ZONE_2};

        // Every defined member count (including zero to disable a zone) and
        // every MIDI 1.0 pitch-bend range value is accepted on both MPE zones.
        for (final int zone: zones)
        {
            for (int members = 0; members <= 15; members++)
                output.configureMPE (zone, members);
            for (int range = 0; range <= 127; range++)
                output.sendMPEPitchbendRange (zone, range);
        }
        if (output.messages.size () != 896)
            throw new AssertionError ("Expected 896 valid MPE RPN messages, got " + output.messages.size ());
        for (final int [] message: output.messages)
            if (message[0] != AbstractMidiOutput.ZONE_1 && message[0] != AbstractMidiOutput.ZONE_2)
                throw new AssertionError ("MPE RPN was sent on a non-master channel");

        // Exhaust all possible 8-bit zone/status values: only the two MPE
        // master-channel statuses are valid.
        for (int zone = 0; zone <= 0xFF; zone++)
            if (zone != AbstractMidiOutput.ZONE_1 && zone != AbstractMidiOutput.ZONE_2)
            {
                final int invalidZone = zone;
                rejectWithoutOutput (output, () -> output.configureMPE (invalidZone, 15));
                rejectWithoutOutput (output, () -> output.sendMPEPitchbendRange (invalidZone, 48));
            }

        for (int members = -1; members <= 128; members++)
            if (members < 0 || members > 15)
            {
                final int invalidMembers = members;
                rejectWithoutOutput (output, () -> output.configureMPE (AbstractMidiOutput.ZONE_1, invalidMembers));
            }

        rejectWithoutOutput (output, () -> output.sendMPEPitchbendRange (AbstractMidiOutput.ZONE_1, -1));
        rejectWithoutOutput (output, () -> output.sendMPEPitchbendRange (AbstractMidiOutput.ZONE_2, 128));

        System.out.println ("Push 1 MPE output validation passed: 896 valid RPN messages; all 254 invalid 8-bit zones and out-of-range member/range values rejected without partial output.");
    }

    private static void rejectWithoutOutput (final CaptureOutput output, final Runnable action)
    {
        final int before = output.messages.size ();
        try { action.run (); }
        catch (final IllegalArgumentException expected)
        {
            if (output.messages.size () != before)
                throw new AssertionError ("Invalid MPE operation emitted a partial RPN sequence");
            return;
        }
        throw new AssertionError ("Invalid MPE operation was accepted");
    }
}
