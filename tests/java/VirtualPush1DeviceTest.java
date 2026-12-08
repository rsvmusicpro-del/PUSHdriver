import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.controller.ableton.push.controller.Push1DisplayProtocol;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Deterministic hardware-surface tests; no Push, MIDI driver or DAW required. */
public final class VirtualPush1DeviceTest
{
    public static void main (final String [] args)
    {
        final List<int[]> input = new ArrayList<> ();
        final List<String> sysexInput = new ArrayList<> ();
        final VirtualPush1Device device = new VirtualPush1Device (
            new VirtualPush1Device.MidiLink () {
                @Override public void shortMessage (int status, int data1, int data2)
                { input.add (new int [] { status, data1, data2 }); }
                @Override public void sysex (String frame) { sysexInput.add (frame); }
            }, null);

        // Push 1 note 36 is bottom-left; note 99 is top-right.
        if (VirtualPush1Device.padNote (0, 0) != 36 || VirtualPush1Device.padNote (7, 7) != 99)
            throw new AssertionError ("Push 1 physical pad origin/orientation regression");
        // The shared coordinate contract must agree with the physical MIDI
        // endpoint for every pad, not only the two corners.
        for (int note = 36; note <= 99; note++)
        {
            final int index = note - 36;
            final int column = index % 8;
            final int row = index / 8;
            if (Push1PadGrid.indexForNote (note) != index
                    || Push1PadGrid.noteForIndex (index) != note
                    || Push1PadGrid.indexForCoordinate (column, row) != index
                    || VirtualPush1Device.padNote (row, column) != note
                    || Push1PadGrid.columnForIndex (index) != column
                    || Push1PadGrid.rowForIndex (index) != row)
                throw new AssertionError ("Push 1 pad coordinate/MIDI contract diverged at note " + note);
        }
        if (Push1PadGrid.indexForNote (35) != -1 || Push1PadGrid.indexForNote (100) != -1
                || Push1PadGrid.noteForIndex (-1) != -1 || Push1PadGrid.noteForIndex (64) != -1
                || Push1PadGrid.indexForCoordinate (8, 0) != -1 || Push1PadGrid.indexForCoordinate (0, 8) != -1)
            throw new AssertionError ("Push 1 pad coordinate contract accepted an out-of-range address");

        // Every physical pad has a stable, unique note identity and velocity.
        for (int row = 0; row < 8; row++)
            for (int col = 0; col < 8; col++)
            {
                final int note = VirtualPush1Device.padNote (row, col);
                device.pressPad (row, col, 100);
                if (!device.isPadPressed (row, col) || input.get (input.size () - 1)[1] != note)
                    throw new AssertionError ("Pad press mapping failed at " + row + "," + col);
                device.pressPadPressure (row, col, 72);
                if (input.get (input.size () - 1)[0] != VirtualPush1Device.POLY_AFTERTOUCH
                        || input.get (input.size () - 1)[1] != note || device.getPadPressure (row, col) != 72)
                    throw new AssertionError ("Pad polyphonic aftertouch mapping failed");
                device.releasePad (row, col);
                if (device.isPadPressed (row, col) || device.getPadPressure (row, col) != 0
                        || input.get (input.size () - 1)[0] != VirtualPush1Device.NOTE_OFF)
                    throw new AssertionError ("Pad release mapping failed at " + row + "," + col);
            }
        if (input.size () != 192)
            throw new AssertionError ("Expected 192 pad note/aftertouch messages");

        // Full hardware button groups follow the independent Push 1 CC map.
        for (int i = 0; i < 8; i++)
        {
            device.tapButton (VirtualPush1Device.TOP_ROW_FIRST + i);
            device.tapButton (VirtualPush1Device.BOTTOM_ROW_FIRST + i);
            device.tapButton (VirtualPush1Device.REPEAT_BUTTON_FIRST + i);
        }
        // Button matrix, Shift chord and transport button are actual CC events.
        if (VirtualPush1Device.TAP_TEMPO != 3 || VirtualPush1Device.METRONOME != 9
                || VirtualPush1Device.IN != 62 || VirtualPush1Device.OUT != 63)
            throw new AssertionError ("Push 1 Tap Tempo/Metronome/In/Out CC mapping regression");
        if (VirtualPush1Device.SHIFT != 49 || VirtualPush1Device.LEFT != 44
                || VirtualPush1Device.RIGHT != 45 || VirtualPush1Device.UP != 46
                || VirtualPush1Device.DOWN != 47 || VirtualPush1Device.PLAY != 85
                || VirtualPush1Device.RECORD != 86 || VirtualPush1Device.NEW != 87
                || VirtualPush1Device.DEVICE != 110 || VirtualPush1Device.BROWSE != 111
                || VirtualPush1Device.TRACK != 112 || VirtualPush1Device.CLIP != 113)
            throw new AssertionError ("Push 1 button CC mapping regression");
        for (int i = 0; i < 8; i++)
        {
            if (VirtualPush1Device.TOP_ROW_FIRST + i != 20 + i
                    || VirtualPush1Device.REPEAT_BUTTON_FIRST + i != 36 + i
                    || VirtualPush1Device.BOTTOM_ROW_FIRST + i != 102 + i)
                throw new AssertionError ("Push 1 row/repeat CC mapping regression");
        }
        if (VirtualPush1Device.MASTER != 28 || VirtualPush1Device.STOP != 29
                || VirtualPush1Device.SELECT != 48 || VirtualPush1Device.NOTE != 50
                || VirtualPush1Device.SESSION != 51 || VirtualPush1Device.ADD_EFFECT != 52
                || VirtualPush1Device.ADD_TRACK != 53 || VirtualPush1Device.OCTAVE_DOWN != 54
                || VirtualPush1Device.OCTAVE_UP != 55 || VirtualPush1Device.REPEAT != 56
                || VirtualPush1Device.ACCENT != 57 || VirtualPush1Device.SCALES != 58
                || VirtualPush1Device.USER != 59 || VirtualPush1Device.MUTE != 60
                || VirtualPush1Device.SOLO != 61 || VirtualPush1Device.DUPLICATE != 88
                || VirtualPush1Device.AUTOMATION != 89 || VirtualPush1Device.FIXED_LENGTH != 90
                || VirtualPush1Device.PAN_SEND != 115 || VirtualPush1Device.QUANTIZE != 116
                || VirtualPush1Device.DOUBLE != 117 || VirtualPush1Device.DELETE != 118
                || VirtualPush1Device.UNDO != 119)
            throw new AssertionError ("Push 1 extended button CC mapping regression");
        if (VirtualPush1Device.encodeRelativeSteps (1) != 1
                || VirtualPush1Device.encodeRelativeSteps (-1) != 127
                || VirtualPush1Device.encodeRelativeSteps (-63) != 65)
            throw new AssertionError ("Relative encoder two's-complement encoding regression");
        expectInvalid (() -> VirtualPush1Device.encodeRelativeSteps (64));
        final int beforeZeroDelta = input.size ();
        device.turnEncoderBy (0, 0);
        device.turnSmallEncoderBy (0, 0);
        if (input.size () != beforeZeroDelta)
            throw new AssertionError ("Zero relative movement must not emit MIDI");
        device.pressButton (VirtualPush1Device.SHIFT);
        device.pressButton (VirtualPush1Device.LEFT);
        if (!device.isButtonPressed (VirtualPush1Device.SHIFT) || !device.isButtonPressed (VirtualPush1Device.LEFT))
            throw new AssertionError ("Shift+Left chord state was not retained");
        device.releaseButton (VirtualPush1Device.LEFT);
        device.releaseButton (VirtualPush1Device.SHIFT);
        device.tapButton (VirtualPush1Device.PLAY);

        // Nine main encoders, two small encoders, touch and ribbon controls.
        for (int i = 0; i < 9; i++)
        {
            device.turnEncoderBy (i, i + 1);
            device.touchEncoder (i, true);
            device.touchEncoder (i, false);
            if (input.get (input.size () - 1)[0] != VirtualPush1Device.NOTE_ON
                    || input.get (input.size () - 1)[1] != i || input.get (input.size () - 1)[2] != 0)
                throw new AssertionError ("Encoder touch release must be Note On velocity zero");
        }
        device.turnSmallEncoder (0, 17);
        device.turnSmallEncoder (1, 18);
        device.touchSmallEncoder (0, true);
        device.touchSmallEncoder (1, true);
        device.touchSmallEncoder (0, false);
        device.touchSmallEncoder (1, false);
        device.touchRibbon (true);
        device.moveRibbon (8192);
        device.touchRibbon (false);
        if (input.get (input.size () - 1)[0] != VirtualPush1Device.NOTE_ON
                || input.get (input.size () - 1)[1] != 12 || input.get (input.size () - 1)[2] != 0)
            throw new AssertionError ("Ribbon touch release must be Note On velocity zero");

        // Use the extension's actual Push 1 LCD encoder, then decode the output.
        for (int row = 0; row < 4; row++)
        {
            final String text = (row == 0 ? "A" : " ").repeat (68);
            device.receiveSysex (Push1DisplayProtocol.encodeLine (row, text));
        }
        if (device.getLcdRow (0).length () != 68 || device.getLcdRow (0).charAt (0) != 'A'
                || device.getLcdRow (3).charAt (0) != ' ')
            throw new AssertionError ("LCD row decoding failed");

        // Push 1 pad and lower-button RGB SysEx: 4-bit components are
        // expanded into the full 8-bit RGB channel values.
        device.receiveSysex ("F0 47 7F 15 04 00 08 00 0F 00 08 00 04 00 F7");
        final int [] rgb = device.getPadRgb (0, 0);
        if (rgb[0] != 240 || rgb[1] != 128 || rgb[2] != 64)
            throw new AssertionError ("Pad RGB SysEx decoding failed");
        device.receiveSysex ("F0 47 7F 15 04 00 08 40 01 02 03 04 05 06 F7");
        final int [] lowerButtonRgb = device.getBottomRowRgb (0);
        if (lowerButtonRgb[0] != 18 || lowerButtonRgb[1] != 52 || lowerButtonRgb[2] != 86)
            throw new AssertionError ("Bottom-row RGB SysEx decoding failed");

        // MIDI SysEx hexadecimal text is case-insensitive at the wire-byte
        // representation boundary; lower-case F0/F7 must not be rejected.
        device.receiveSysex ("f0 47 7f 15 04 00 08 01 0a 0b 0c 0d 0e 0f f7");
        final int [] lowerCaseRgb = device.getPadRgb (0, 1);
        if (lowerCaseRgb[0] != 171 || lowerCaseRgb[1] != 205 || lowerCaseRgb[2] != 239)
            throw new AssertionError ("Lower-case RGB SysEx frame was not decoded");

        final String lowerCaseLcd = Push1DisplayProtocol.encodeLine (1, "L".repeat (68)).toLowerCase (Locale.ROOT);
        device.receiveSysex (lowerCaseLcd);
        if (!"L".repeat (68).equals (device.getLcdRow (1)))
            throw new AssertionError ("Lower-case LCD SysEx frame was not decoded");

        final String lowerCaseInput = "f0 47 7f 15 04 00 08 02 01 02 03 04 05 06 f7";
        device.injectSysex (lowerCaseInput);
        if (!lowerCaseInput.equals (sysexInput.get (sysexInput.size () - 1)))
            throw new AssertionError ("Lower-case injected SysEx was not forwarded unchanged");
        expectInvalid (() -> device.receiveSysex ("F0 47 7F 15 04 00 08 00 10 00 08 00 04 00 F7"));
        expectInvalid (() -> device.receiveSysex ("F0 47 7F 15 5C 00 01 00 F7"));

        // Output note/CC messages update observable hardware LED state.
        device.receiveShort (VirtualPush1Device.NOTE_ON, 36, 5);
        device.receiveShort (VirtualPush1Device.NOTE_OFF, 36, 0);
        device.receiveShort (VirtualPush1Device.CHANNEL_STATUS, 49, 3);
        if (device.getNoteLed (36) != 0 || device.getCCLed (49) != 3)
            throw new AssertionError ("LED feedback capture failed");

        expectInvalid (() -> device.pressPad (0, 0, 128));
        expectInvalid (() -> device.moveRibbon (16384));
        expectInvalid (() -> VirtualPush1Device.padNote (8, 0));
        expectInvalid (() -> device.receiveSysex ("F0 01 F7"));
        expectInvalid (() -> device.injectSysex ("F0 47 7F 15 04 00 08 00 80 00 00 00 00 00 F7"));

        System.out.println ("Virtual Push 1 device passed: 64 pads, buttons/Shift, "
            + "11 encoders, touch/ribbon, 4x68 LCD, LED feedback and MIDI transport.");
    }

    private static void expectInvalid (final Runnable action)
    {
        try { action.run (); }
        catch (final IllegalArgumentException expected) { return; }
        throw new AssertionError ("Invalid hardware event was accepted");
    }
}
