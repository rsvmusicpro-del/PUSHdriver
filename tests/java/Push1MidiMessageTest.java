import de.mossgrabers.framework.daw.midi.Push1MidiMessage;

/** Boundary and exhaustive tests for MIDI 1.0 output validation. */
public final class Push1MidiMessageTest
{
    private Push1MidiMessageTest () { }

    public static void main (final String [] args)
    {
        for (int status = 0x80; status <= 0xEF; status++)
            for (int data1 = 0; data1 <= 0x7F; data1++)
                for (int data2 = 0; data2 <= 0x7F; data2++)
                    Push1MidiMessage.validateShortMessage (status, data1, data2);

        for (int status = 0; status <= 0xFF; status++)
            if (status < 0x80 || status > 0xEF)
            {
                final int invalidStatus = status;
                expectInvalid (() -> Push1MidiMessage.validateShortMessage (invalidStatus, 0, 0));
            }
        for (int value = -1; value <= 256; value++)
            if (value < 0 || value > 0x7F)
            {
                final int invalidValue = value;
                expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, invalidValue, 0));
                expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, 0, invalidValue));
            }

        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x7F, 0, 0));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0xF0, 0, 0));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x100, 0, 0));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, -1, 0));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, 128, 0));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, 0, -1));
        expectInvalid (() -> Push1MidiMessage.validateShortMessage (0x90, 0, 128));

        final byte [] validBytes = new byte [] {(byte) 0xF0, 0x47, 0x7F, 0x15, 0x18, 0x00, 0x45, 0x00, (byte) 0xF7};
        Push1MidiMessage.validateSysEx (validBytes);
        Push1MidiMessage.validateSysEx ("F0 47 7F 15 18 00 45 00 F7");

        // Exhaust the full eight-bit range for both SysEx representations:
        // every seven-bit payload byte is legal; every high-bit payload byte is not.
        for (int value = 0; value <= 0x7F; value++)
        {
            Push1MidiMessage.validateSysEx (new byte [] {(byte) 0xF0, (byte) value, (byte) 0xF7});
            Push1MidiMessage.validateSysEx (String.format ("F0 %02X F7", value));
        }
        for (int value = 0x80; value <= 0xFF; value++)
        {
            final byte invalid = (byte) value;
            expectInvalid (() -> Push1MidiMessage.validateSysEx (new byte [] {(byte) 0xF0, invalid, (byte) 0xF7}));
            final String invalidFrame = String.format ("F0 %02X F7", value);
            expectInvalid (() -> Push1MidiMessage.validateSysEx (invalidFrame));
        }
        expectInvalid (() -> Push1MidiMessage.validateSysEx ((byte []) null));
        expectInvalid (() -> Push1MidiMessage.validateSysEx (new byte [0]));
        expectInvalid (() -> Push1MidiMessage.validateSysEx (new byte [] {(byte) 0xF0}));
        expectInvalid (() -> Push1MidiMessage.validateSysEx (new byte [] {0x00, (byte) 0xF7}));
        expectInvalid (() -> Push1MidiMessage.validateSysEx (new byte [] {(byte) 0xF0, (byte) 0x80, (byte) 0xF7}));
        expectInvalid (() -> Push1MidiMessage.validateSysEx ((String) null));
        expectInvalid (() -> Push1MidiMessage.validateSysEx ("F0 47 F7 trailing"));
        expectInvalid (() -> Push1MidiMessage.validateSysEx ("F0 GG F7"));
        expectInvalid (() -> Push1MidiMessage.validateSysEx ("F0 80 F7"));
        expectInvalid (() -> Push1MidiMessage.validateSysEx ("F0 47"));

        System.out.println ("Push 1 MIDI output validation passed: 1,835,008 valid channel messages and malformed short/SysEx boundaries rejected.");
    }

    private static void expectInvalid (final Runnable action)
    {
        try { action.run (); }
        catch (final IllegalArgumentException expected) { return; }
        throw new AssertionError ("Malformed MIDI output was accepted");
    }
}
