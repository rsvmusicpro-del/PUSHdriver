// Copyright (C) 2026 PUSHdriver contributors
// Licensed under the same LGPLv3 terms as the adapted DrivenByMoss controller code.
package de.mossgrabers.controller.ableton.push.controller;

/** Encoder for the fixed-width Push 1 LCD SysEx line protocol. */
public final class Push1DisplayProtocol
{
    public static final int LINE_COUNT = 4;
    public static final int LINE_WIDTH = 68;
    private static final char [] HEX_DIGITS = "0123456789ABCDEF".toCharArray ();

    private Push1DisplayProtocol ()
    {
    }

    /**
     * Encode one complete 68-character LCD row.
     *
     * @param row Zero-based LCD row
     * @param text Exactly 68 Unicode code points; non-ASCII characters are replaced with '?'
     * @return Space-separated hexadecimal SysEx bytes
     */
    public static String encodeLine (final int row, final String text)
    {
        if (row < 0 || row >= LINE_COUNT)
            throw new IllegalArgumentException ("Push 1 LCD row must be in [0,3]");
        if (text == null || text.codePointCount (0, text.length ()) != LINE_WIDTH)
            throw new IllegalArgumentException ("Push 1 LCD rows must contain exactly 68 code points");

        final StringBuilder result = new StringBuilder (230);
        appendByte (result, 0xF0);
        appendByte (result, 0x47);
        appendByte (result, 0x7F);
        appendByte (result, 0x15);
        appendByte (result, 0x18 + row);
        appendByte (result, 0x00);
        appendByte (result, 0x45);
        appendByte (result, 0x00);

        for (int offset = 0; offset < text.length ();)
        {
            final int codePoint = text.codePointAt (offset);
            offset += Character.charCount (codePoint);
            appendByte (result, codePoint <= 0x7F ? codePoint : '?');
        }

        appendByte (result, 0xF7);
        return result.toString ();
    }


    /** Append one seven-bit MIDI byte as two uppercase hexadecimal digits. */
    private static void appendByte (final StringBuilder target, final int value)
    {
        if (target.length () > 0)
            target.append (' ');
        target.append (HEX_DIGITS[(value >>> 4) & 0x0F]);
        target.append (HEX_DIGITS[value & 0x0F]);
    }
}
