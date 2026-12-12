// Copyright (C) 2026 PUSHdriver contributors
// Licensed under the same LGPLv3 terms as the adapted DrivenByMoss MIDI framework code.
package de.mossgrabers.framework.daw.midi;

/**
 * Strict MIDI 1.0 wire-format validation at the Push 1 host-output boundary.
 * Values are rejected rather than masked: silently truncating invalid data can
 * turn a programming error into a different, valid hardware command.
 */
public final class Push1MidiMessage
{
    private Push1MidiMessage () { }

    /** Validate a zero-based MIDI channel number without allowing status-byte carry. */
    public static void validateChannel (final int channel)
    {
        if (channel < 0 || channel > 15)
            throw new IllegalArgumentException ("MIDI channel must be in [0,15]");
    }

    /** Validate the master-channel status used by the two MPE zones. */
    public static void validateMpeZone (final int zone)
    {
        if (zone != 0xB0 && zone != 0xBF)
            throw new IllegalArgumentException ("MPE zone must use lower-zone master 0xB0 or upper-zone master 0xBF");
    }

    /** Validate the MPE member-channel count (zero disables the zone). */
    public static void validateMpeMemberChannelCount (final int count)
    {
        if (count < 0 || count > 15)
            throw new IllegalArgumentException ("MPE member-channel count must be in [0,15]");
    }

    /** Validate a MIDI data byte. */
    public static void validateDataByte (final int value, final String label)
    {
        if (value < 0 || value > 0x7F)
            throw new IllegalArgumentException (label + " must be in [0,127]");
    }

    /** Validate a three-byte channel-voice message before it reaches Bitwig. */
    public static void validateShortMessage (final int status, final int data1, final int data2)
    {
        if (status < 0x80 || status > 0xEF)
            throw new IllegalArgumentException ("MIDI channel status must be in [0x80,0xEF]");
        validateDataByte (data1, "MIDI data1");
        validateDataByte (data2, "MIDI data2");
    }

    /** Validate a complete MIDI SysEx byte frame. */
    public static void validateSysEx (final byte [] data)
    {
        if (data == null || data.length < 2)
            throw new IllegalArgumentException ("MIDI SysEx must contain F0 and F7");
        if ((data[0] & 0xFF) != 0xF0 || (data[data.length - 1] & 0xFF) != 0xF7)
            throw new IllegalArgumentException ("MIDI SysEx must start with F0 and end with F7");
        for (int index = 1; index < data.length - 1; index++)
            if ((data[index] & 0xFF) > 0x7F)
                throw new IllegalArgumentException ("MIDI SysEx payload bytes must be seven-bit values");
    }

    /** Validate a whitespace-separated hexadecimal MIDI SysEx frame. */
    public static void validateSysEx (final String frame)
    {
        if (frame == null)
            throw new IllegalArgumentException ("MIDI SysEx frame must not be null");
        final String trimmed = frame.trim ();
        if (trimmed.isEmpty ())
            throw new IllegalArgumentException ("MIDI SysEx frame must not be empty");
        final String [] tokens = trimmed.split ("\\s+");
        if (tokens.length < 2 || !tokens[0].equalsIgnoreCase ("F0")
                || !tokens[tokens.length - 1].equalsIgnoreCase ("F7"))
            throw new IllegalArgumentException ("MIDI SysEx must start with F0 and end with F7");
        for (int index = 0; index < tokens.length; index++)
        {
            final String token = tokens[index];
            if (token.length () != 2)
                throw new IllegalArgumentException ("MIDI SysEx tokens must be two hexadecimal digits");
            final int value;
            try { value = Integer.parseInt (token, 16); }
            catch (final NumberFormatException exception)
            {
                throw new IllegalArgumentException ("MIDI SysEx contains a non-hexadecimal token", exception);
            }
            if (index > 0 && index < tokens.length - 1 && value > 0x7F)
                throw new IllegalArgumentException ("MIDI SysEx payload bytes must be seven-bit values");
        }
    }
}
