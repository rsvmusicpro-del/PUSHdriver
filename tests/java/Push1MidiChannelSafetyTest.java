import de.mossgrabers.framework.daw.midi.AbstractMidiOutput;

/** Regression tests for channel arithmetic and transactional program changes. */
public final class Push1MidiChannelSafetyTest
{
    private Push1MidiChannelSafetyTest () { }

    private static final class CaptureOutput extends AbstractMidiOutput
    {
        private final java.util.List<int []> messages = new java.util.ArrayList<> ();
        @Override protected void sendMidiShort (final int status, final int data1, final int data2)
        {
            this.messages.add (new int [] {status, data1, data2});
        }
        @Override public void sendSysex (final byte [] data) { }
        @Override public void sendSysex (final String data) { }
    }

    public static void main (final String [] args)
    {
        final CaptureOutput output = new CaptureOutput ();
        output.sendCCEx (0, 1, 2);
        output.sendCCEx (15, 1, 2);
        output.sendNoteEx (0, 60, 100);
        output.sendNoteEx (15, 60, 100);
        output.sendPolyphonicAftertouch (0, 60, 90);
        output.sendPolyphonicAftertouch (15, 60, 90);
        output.sendChannelAftertouch (0, 90, 0);
        output.sendChannelAftertouch (15, 90, 0);
        output.sendPitchbend (0, 0, 64);
        output.sendPitchbend (15, 127, 64);
        output.sendProgramChange (0, 1, 2, 3);
        output.sendProgramChange (15, 1, 2, 3);
        if (output.messages.size () != 18)
            throw new AssertionError ("Valid channel messages were not passed through");

        assertStatus (output.messages.get (0), 0xB0);
        assertStatus (output.messages.get (1), 0xBF);
        assertStatus (output.messages.get (2), 0x90);
        assertStatus (output.messages.get (3), 0x9F);
        assertStatus (output.messages.get (4), 0xA0);
        assertStatus (output.messages.get (5), 0xAF);
        assertStatus (output.messages.get (6), 0xD0);
        assertStatus (output.messages.get (7), 0xDF);
        assertStatus (output.messages.get (8), 0xE0);
        assertStatus (output.messages.get (9), 0xEF);
        assertStatus (output.messages.get (14), 0xC0);
        assertStatus (output.messages.get (17), 0xCF);

        expectInvalid (() -> output.sendCCEx (-1, 1, 2));
        expectInvalid (() -> output.sendCCEx (16, 1, 2));
        expectInvalid (() -> output.sendCCEx (31, 1, 2));
        expectInvalid (() -> output.sendNoteEx (-1, 60, 100));
        expectInvalid (() -> output.sendNoteEx (16, 60, 100));
        expectInvalid (() -> output.sendPolyphonicAftertouch (16, 60, 90));
        expectInvalid (() -> output.sendChannelAftertouch (-1, 90, 0));
        expectInvalid (() -> output.sendPitchbend (16, 0, 64));

        final int beforeInvalidProgram = output.messages.size ();
        expectInvalid (() -> output.sendProgramChange (16, 1, 2, 3));
        if (output.messages.size () != beforeInvalidProgram)
            throw new AssertionError ("Invalid program change emitted a partial bank-select sequence");

        final int beforeInvalidBank = output.messages.size ();
        expectInvalid (() -> output.sendProgramChange (0, 128, 2, 3));
        if (output.messages.size () != beforeInvalidBank)
            throw new AssertionError ("Invalid bank value emitted a partial program-change sequence");

        System.out.println ("Push 1 MIDI channel safety passed: channels 0 and 15 preserved; out-of-range channel carry and partial program changes rejected.");
    }

    private static void assertStatus (final int [] message, final int expected)
    {
        if (message[0] != expected)
            throw new AssertionError ("Expected status 0x" + Integer.toHexString (expected)
                + " but got 0x" + Integer.toHexString (message[0]));
    }

    private static void expectInvalid (final Runnable action)
    {
        try { action.run (); }
        catch (final IllegalArgumentException expected) { return; }
        throw new AssertionError ("Invalid MIDI channel or value was accepted");
    }
}
