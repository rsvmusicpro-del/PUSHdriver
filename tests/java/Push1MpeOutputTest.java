import de.mossgrabers.framework.daw.midi.AbstractMidiOutput;

/** Regression tests for MPE zone selection and atomic RPN output. */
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
        output.configureMPE (AbstractMidiOutput.ZONE_1, 15);
        output.configureMPE (AbstractMidiOutput.ZONE_2, 0);
        output.sendMPEPitchbendRange (AbstractMidiOutput.ZONE_1, 96);
        output.sendMPEPitchbendRange (AbstractMidiOutput.ZONE_2, 48);
        if (output.messages.size () != 14)
            throw new AssertionError ("Valid MPE RPN sequences were not fully emitted");
        for (final int [] message: output.messages)
            if (message[0] != AbstractMidiOutput.ZONE_1 && message[0] != AbstractMidiOutput.ZONE_2)
                throw new AssertionError ("MPE RPN was sent on a non-master channel");

        rejectWithoutOutput (output, () -> output.configureMPE (0xB1, 15));
        rejectWithoutOutput (output, () -> output.configureMPE (0xC0, 15));
        rejectWithoutOutput (output, () -> output.configureMPE (AbstractMidiOutput.ZONE_1, 16));
        rejectWithoutOutput (output, () -> output.configureMPE (AbstractMidiOutput.ZONE_2, -1));
        rejectWithoutOutput (output, () -> output.sendMPEPitchbendRange (0xB1, 48));
        rejectWithoutOutput (output, () -> output.sendMPEPitchbendRange (AbstractMidiOutput.ZONE_1, 128));

        System.out.println ("Push 1 MPE output validation passed: lower/upper master zones accepted; invalid zones and partial RPN sequences rejected.");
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
