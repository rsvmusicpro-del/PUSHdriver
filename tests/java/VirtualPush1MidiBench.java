import de.mossgrabers.framework.daw.midi.IMidiInput;
import de.mossgrabers.framework.daw.midi.IMidiOutput;
import de.mossgrabers.framework.daw.midi.INoteInput;
import de.mossgrabers.framework.daw.midi.INoteRepeat;
import de.mossgrabers.framework.daw.midi.ArpeggiatorMode;
import de.mossgrabers.framework.daw.midi.MidiShortCallback;
import de.mossgrabers.framework.daw.midi.MidiSysExCallback;
import de.mossgrabers.framework.controller.hardware.BindType;
import de.mossgrabers.framework.controller.hardware.IHwButton;
import de.mossgrabers.framework.controller.hardware.IHwContinuousControl;
import de.mossgrabers.framework.controller.hardware.IHwRelativeKnob;
import de.mossgrabers.framework.controller.hardware.IHwFader;
import de.mossgrabers.framework.controller.valuechanger.RelativeEncoding;
import de.mossgrabers.framework.utils.ButtonEvent;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * API-17-compatible virtual Push 1 MIDI transport.
 *
 * It substitutes IMidiInput/IMidiOutput at the framework boundary, allowing
 * deterministic short-message and SysEx tests without a physical controller.
 * It intentionally does not pretend to emulate Bitwig's model or every mode.
 */
public final class VirtualPush1MidiBench
{
    private final List<String> output = new ArrayList<> ();
    private final List<int[]> rawInputOutput = new ArrayList<> ();
    private final List<ButtonBinding> buttonBindings = new ArrayList<> ();
    private final List<ContinuousBinding> continuousBindings = new ArrayList<> ();
    private final List<TouchBinding> touchBindings = new ArrayList<> ();
    private final List<PadInputEvent> padInputEvents = new ArrayList<> ();
    private final List<int[]> rawDeviceInput = new ArrayList<> ();
    private int dispatchedAftertouchEvents;
    private int defaultNoteInputQueries;
    private final List<String> rawDeviceSysex = new ArrayList<> ();
    private int dispatchedButtonEvents;
    private int dispatchedEncoderEvents;
    private int dispatchedTouchEvents;
    private int dispatchedPitchbendEvents;
    private MidiShortCallback shortCallback;
    private MidiSysExCallback sysexCallback;
    private final IMidiInput input;
    private final INoteRepeat noteRepeat;
    private final INoteRepeat [] availableNoteRepeat = new INoteRepeat [1];
    private final INoteInput defaultNoteInput;
    private final IMidiOutput midiOutput;
    private final VirtualPush1Device device;

    public VirtualPush1MidiBench ()
    {
        final NoteRepeatState repeatState = new NoteRepeatState ();
        this.noteRepeat = (INoteRepeat) Proxy.newProxyInstance (
            INoteRepeat.class.getClassLoader (), new Class<?> [] { INoteRepeat.class },
            (proxy, method, args) -> repeatState.invoke (method.getName (), args));
        this.defaultNoteInput = (INoteInput) Proxy.newProxyInstance (
            INoteInput.class.getClassLoader (), new Class<?> [] { INoteInput.class },
            (proxy, method, args) -> method.getName ().equals ("getNoteRepeat")
                ? this.availableNoteRepeat[0] : defaultValue (method.getReturnType ()));
        this.input = (IMidiInput) Proxy.newProxyInstance (
            IMidiInput.class.getClassLoader (), new Class<?> [] { IMidiInput.class },
            (proxy, method, args) -> {
                switch (method.getName ())
                {
                    case "setMidiCallback" -> this.shortCallback = (MidiShortCallback) args[0];
                    case "setSysexCallback" -> this.sysexCallback = (MidiSysExCallback) args[0];
                    case "getDefaultNoteInput" -> { this.defaultNoteInputQueries++; return this.defaultNoteInput; }
                    case "sendRawMidiEvent" -> this.rawInputOutput.add (new int [] {
                        (int) args[0], (int) args[1], (int) args[2] });
                    case "bind" -> {
                        if (args[0] instanceof IHwButton button)
                            this.buttonBindings.add (new ButtonBinding (button, (BindType) args[1],
                                (int) args[2], (int) args[3], args.length > 4 && args[4] instanceof Integer value ? value : -1));
                        else if (args[0] instanceof IHwContinuousControl control)
                            this.continuousBindings.add (new ContinuousBinding (control, (BindType) args[1],
                                (int) args[2], (int) args[3]));
                    }
                    case "bindTouch" -> {
                        if (args[0] instanceof IHwContinuousControl control)
                            this.touchBindings.add (new TouchBinding (control, (BindType) args[1],
                                (int) args[2], (int) args[3]));
                    }
                    case "unbind" -> {
                        this.buttonBindings.removeIf (binding -> binding.button () == args[0]);
                        this.continuousBindings.removeIf (binding -> binding.control () == args[0]);
                        this.touchBindings.removeIf (binding -> binding.control () == args[0]);
                    }
                    case "toString" -> { return "Virtual Push 1 MIDI input"; }
                    default -> { return defaultValue (method.getReturnType ()); }
                }
                return null;
            });
        this.midiOutput = (IMidiOutput) Proxy.newProxyInstance (
            IMidiOutput.class.getClassLoader (), new Class<?> [] { IMidiOutput.class },
            (proxy, method, args) -> {
                if (method.getName ().startsWith ("send"))
                {
                    this.output.add (method.getName () + " " + Arrays.toString (args));
                    this.routeOutputToDevice (method.getName (), args);
                }
                return defaultValue (method.getReturnType ());
            });
        this.device = new VirtualPush1Device (new VirtualPush1Device.MidiLink () {
            @Override public void shortMessage (int status, int data1, int data2)
            {
                final int family = status & 0xF0;
                if (family == 0xB0 || family == 0xE0)
                    VirtualPush1MidiBench.this.dispatchBindings (status, data1, data2);
                else
                {
                    if (VirtualPush1MidiBench.this.shortCallback == null)
                        throw new IllegalStateException ("No short-message callback is registered");
                    VirtualPush1MidiBench.this.shortCallback.handleMidi (status, data1, data2);
                    if ((status & 0xF0) == VirtualPush1Device.POLY_AFTERTOUCH)
                        VirtualPush1MidiBench.this.dispatchedAftertouchEvents++;
                    VirtualPush1MidiBench.this.dispatchBindings (status, data1, data2);
                }
            }
            @Override public void sysex (String frame)
            {
                if (VirtualPush1MidiBench.this.sysexCallback == null)
                    throw new IllegalStateException ("No SysEx callback is registered");
                VirtualPush1MidiBench.this.sysexCallback.handleMidi (frame);
            }
        }, new VirtualPush1Device.EventListener () {
            @Override public void onShortMessage (int status, int data1, int data2)
            { VirtualPush1MidiBench.this.rawDeviceInput.add (new int [] { status, data1, data2 }); }
            @Override public void onSysex (String frame)
            { VirtualPush1MidiBench.this.rawDeviceSysex.add (frame); }
        });
    }

    public IMidiInput input () { return this.input; }
    public List<int []> rawInputOutput ()
    { return this.rawInputOutput.stream ().map (int []::clone).toList (); }
    public INoteRepeat noteRepeat () { return this.noteRepeat; }
    public int getDefaultNoteInputQueries () { return this.defaultNoteInputQueries; }
    public void setNoteRepeatAvailable (final boolean available) { this.availableNoteRepeat[0] = available ? this.noteRepeat : null; }
    public IMidiOutput output () { return this.midiOutput; }
    public VirtualPush1Device device () { return this.device; }


    /** Mutable INoteRepeat state used by production Note Repeat mode tests. */
    private static final class NoteRepeatState
    {
        private boolean active;
        private boolean shuffle;
        private boolean pressure;
        private boolean freeRunning;
        private boolean latch;
        private double period = 0.25;
        private double noteLength = 0.25;
        private int octaves = 1;
        private ArpeggiatorMode mode = ArpeggiatorMode.UP;

        Object invoke (final String method, final Object [] args)
        {
            switch (method)
            {
                case "toggleActive": this.active = !this.active; return null;
                case "isActive": return this.active;
                case "setActive": this.active = (boolean) args[0]; return null;
                case "setPeriod": this.period = (double) args[0]; return null;
                case "getPeriod": return this.period;
                case "setNoteLength": this.noteLength = (double) args[0]; return null;
                case "getNoteLength": return this.noteLength;
                case "isShuffle": return this.shuffle;
                case "toggleShuffle": this.shuffle = !this.shuffle; return null;
                case "usePressure": return this.pressure;
                case "toggleUsePressure": this.pressure = !this.pressure; return null;
                case "getOctaves": return this.octaves;
                case "setOctaves": this.octaves = Math.max (0, Math.min (8, (int) args[0])); return null;
                case "getMode": return this.mode;
                case "setMode": this.mode = (ArpeggiatorMode) args[0]; return null;
                case "isFreeRunning": return this.freeRunning;
                case "toggleIsFreeRunning": this.freeRunning = !this.freeRunning; return null;
                case "toggleLatchActive": this.latch = !this.latch; return null;
                case "isLatchActive": return this.latch;
                case "setLatchActive": this.latch = (boolean) args[0]; return null;
                default: return null;
            }
        }
    }

    /** Exact velocity delivered to a production-bound physical pad button. */
    public record PadInputEvent (int note, ButtonEvent event, double velocity) { }

    private record ButtonBinding (IHwButton button, BindType type, int channel, int control, int value) { }
    private record ContinuousBinding (IHwContinuousControl control, BindType type, int channel, int controlNumber) { }
    private record TouchBinding (IHwContinuousControl control, BindType type, int channel, int controlNumber) { }

    /** Deliver MIDI through the actual IMidiInput hardware bindings. */
    private void dispatchBindings (final int status, final int data1, final int data2)
    {
        final int family = status & 0xF0;
        final int channel = status & 0x0F;
        if (family == 0xB0)
        {
            for (final ButtonBinding binding: List.copyOf (this.buttonBindings))
            {
                if (binding.type () != BindType.CC || binding.channel () != channel
                        || binding.control () != data1 || binding.value () >= 0 && binding.value () != data2)
                    continue;
                final boolean pressed = data2 > 0;
                binding.button ().trigger (pressed ? ButtonEvent.DOWN : ButtonEvent.UP, data2 / 127.0);
                this.dispatchedButtonEvents++;
            }
            for (final ContinuousBinding binding: List.copyOf (this.continuousBindings))
            {
                if (!(binding.control () instanceof IHwRelativeKnob knob)
                        || binding.type () != BindType.CC || binding.channel () != channel
                        || binding.controlNumber () != data1)
                    continue;
                final int steps = data2 == 64 ? 0 : data2 > 64 ? data2 - 128 : data2;
                if (steps != 0)
                {
                    knob.handleValue (steps / 61.0);
                    this.dispatchedEncoderEvents++;
                }
            }
        }
        else if (family == 0xE0)
        {
            for (final ContinuousBinding binding: List.copyOf (this.continuousBindings))
                if (binding.control () instanceof IHwFader && binding.type () == BindType.PITCHBEND
                        && binding.channel () == channel && binding.control ().getPitchbendCommand () != null)
                {
                    binding.control ().getPitchbendCommand ().onPitchbend (data1, data2);
                    this.dispatchedPitchbendEvents++;
                }
        }
        else if (family == 0x80 || family == 0x90)
        {
            final boolean pressed = family == 0x90 && data2 > 0;
            for (final ButtonBinding binding: List.copyOf (this.buttonBindings))
                if (binding.type () == BindType.NOTE && binding.channel () == channel && binding.control () == data1
                        && (binding.value () < 0 || binding.value () == data2))
                {
                    final ButtonEvent event = pressed ? ButtonEvent.DOWN : ButtonEvent.UP;
                    final double velocity = data2 / 127.0;
                    if (data1 >= VirtualPush1Device.PAD_FIRST_NOTE
                            && data1 < VirtualPush1Device.PAD_FIRST_NOTE + VirtualPush1Device.PAD_COUNT)
                        this.padInputEvents.add (new PadInputEvent (data1, event, velocity));
                    binding.button ().trigger (event, velocity);
                    this.dispatchedButtonEvents++;
                }
            for (final TouchBinding binding: List.copyOf (this.touchBindings))
                if (binding.type () == BindType.NOTE && binding.channel () == channel && binding.controlNumber () == data1)
                {
                    binding.control ().triggerTouch (pressed);
                    this.dispatchedTouchEvents++;
                }
        }
    }

    private void routeOutputToDevice (final String method, final Object [] args)
    {
        switch (method)
        {
            case "sendCC" -> this.device.receiveShort (0xB0, (int) args[0], (int) args[1]);
            // DrivenByMoss channel arguments are zero-based (0..15).
            case "sendCCEx" -> this.device.receiveShort (0xB0 | (int) args[0], (int) args[1], (int) args[2]);
            case "sendNote" -> this.device.receiveShort (0x90, (int) args[0], (int) args[1]);
            case "sendNoteEx" -> this.device.receiveShort (0x90 | (int) args[0], (int) args[1], (int) args[2]);
            case "sendPitchbend" -> {
                if (args.length == 2)
                    this.device.receiveShort (0xE0, (int) args[0], (int) args[1]);
                else
                    this.device.receiveShort (0xE0 | (int) args[0], (int) args[1], (int) args[2]);
            }
            case "sendSysex" -> {
                final String frame = args[0] instanceof String text
                    ? text
                    : args[0] instanceof byte [] bytes ? toHex (bytes) : null;
                if (frame != null && (isPush1LcdFrame (frame) || isPush1PadRgbFrame (frame)))
                    this.device.receiveSysex (frame);
            }
            default -> { /* Other output types remain visible in capturedOutput(). */ }
        }
    }

    private static boolean isPush1PadRgbFrame (final String frame)
    {
        final String [] tokens = frame.trim ().split ("\\s+");
        return tokens.length == 15 && tokens[0].equalsIgnoreCase ("F0")
            && tokens[1].equalsIgnoreCase ("47") && tokens[2].equalsIgnoreCase ("7F")
            && tokens[3].equalsIgnoreCase ("15") && tokens[4].equalsIgnoreCase ("04")
            && tokens[5].equalsIgnoreCase ("00") && tokens[6].equalsIgnoreCase ("08")
            && tokens[14].equalsIgnoreCase ("F7");
    }

    private static boolean isPush1LcdFrame (final String frame)
    {
        final String [] tokens = frame.trim ().split ("\\s+");
        return tokens.length == 77 && tokens[0].equalsIgnoreCase ("F0")
            && tokens[1].equalsIgnoreCase ("47") && tokens[2].equalsIgnoreCase ("7F")
            && tokens[3].equalsIgnoreCase ("15")
            && (tokens[4].equalsIgnoreCase ("18") || tokens[4].equalsIgnoreCase ("19")
                || tokens[4].equalsIgnoreCase ("1A") || tokens[4].equalsIgnoreCase ("1B"))
            && tokens[5].equalsIgnoreCase ("00") && tokens[6].equalsIgnoreCase ("45")
            && tokens[7].equalsIgnoreCase ("00") && tokens[76].equalsIgnoreCase ("F7");
    }

    private static byte [] hexToBytes (final String frame)
    {
        final String [] tokens = frame.trim ().split ("\\s+");
        final byte [] bytes = new byte [tokens.length];
        for (int i = 0; i < tokens.length; i++)
            bytes[i] = (byte) Integer.parseInt (tokens[i], 16);
        return bytes;
    }

    private static String toHex (final byte [] bytes)
    {
        final StringBuilder frame = new StringBuilder (bytes.length * 3);
        for (final byte value: bytes)
        {
            if (frame.length () > 0)
                frame.append (' ');
            frame.append (String.format ("%02X", value & 0xFF));
        }
        return frame.toString ();
    }

    /** Inject one MIDI 1.0 short message as the Bitwig callback would deliver it. */
    public synchronized void inject (final int status, final int data1, final int data2)
    {
        if (status < 0x80 || status > 0xEF)
            throw new IllegalArgumentException ("Expected a channel MIDI status byte");
        if (data1 < 0 || data1 > 0x7F || data2 < 0 || data2 > 0x7F)
            throw new IllegalArgumentException ("MIDI data bytes must be seven-bit values");
        if (this.shortCallback == null)
            throw new IllegalStateException ("No short-message callback is registered");
        this.shortCallback.handleMidi (status, data1, data2);
    }

    /** Inject a complete hexadecimal SysEx frame. */
    public synchronized void injectSysex (final String frame)
    {
        if (frame == null || !frame.startsWith ("F0 ") || !frame.endsWith (" F7"))
            throw new IllegalArgumentException ("Malformed SysEx boundaries");
        this.rawDeviceSysex.add (frame);
        if (this.sysexCallback == null)
            throw new IllegalStateException ("No SysEx callback is registered");
        this.sysexCallback.handleMidi (frame);
    }

    public List<String> capturedOutput () { return List.copyOf (this.output); }
    public List<int[]> capturedRawInputOutput () { return List.copyOf (this.rawInputOutput); }
    public List<int[]> capturedDeviceInput () { return List.copyOf (this.rawDeviceInput); }
    public List<PadInputEvent> capturedPadInputEvents () { return List.copyOf (this.padInputEvents); }
    public int getDispatchedAftertouchEvents () { return this.dispatchedAftertouchEvents; }
    public List<String> capturedDeviceSysex () { return List.copyOf (this.rawDeviceSysex); }
    public int getDispatchedButtonEvents () { return this.dispatchedButtonEvents; }
    public int getDispatchedEncoderEvents () { return this.dispatchedEncoderEvents; }
    public int getDispatchedTouchEvents () { return this.dispatchedTouchEvents; }
    public int getDispatchedPitchbendEvents () { return this.dispatchedPitchbendEvents; }

    /** Read the production hardware-button long-press state for a bound CC. */
    public boolean isBoundButtonLongPressed (final int cc)
    {
        for (final ButtonBinding binding: this.buttonBindings)
            if (binding.type () == BindType.CC && binding.control () == cc)
                return binding.button ().isLongPressed ();
        throw new IllegalArgumentException ("No production button binding exists for CC " + cc);
    }

    private static Object defaultValue (final Class<?> type)
    {
        if (!type.isPrimitive () || type == void.class) return null;
        if (type == boolean.class) return Boolean.FALSE;
        if (type == byte.class) return Byte.valueOf ((byte) 0);
        if (type == short.class) return Short.valueOf ((short) 0);
        if (type == int.class) return Integer.valueOf (0);
        if (type == long.class) return Long.valueOf (0);
        if (type == float.class) return Float.valueOf (0);
        if (type == double.class) return Double.valueOf (0);
        if (type == char.class) return Character.valueOf ((char) 0);
        return null;
    }

    public static void main (final String [] args)
    {
        final VirtualPush1MidiBench bench = new VirtualPush1MidiBench ();
        final List<int[]> received = new ArrayList<> ();
        final List<String> receivedSysex = new ArrayList<> ();
        bench.input ().setMidiCallback ((status, data1, data2) ->
            received.add (new int [] { status, data1, data2 }));
        bench.input ().setSysexCallback (receivedSysex::add);

        final List<ButtonEvent> buttonEvents = new ArrayList<> ();
        final IHwButton button = (IHwButton) Proxy.newProxyInstance (
            IHwButton.class.getClassLoader (), new Class<?> [] { IHwButton.class },
            (proxy, method, invocationArgs) -> {
                if (method.getName ().equals ("trigger"))
                    buttonEvents.add ((ButtonEvent) invocationArgs[0]);
                return defaultValue (method.getReturnType ());
            });
        bench.input ().bind (button, BindType.CC, 0, VirtualPush1Device.IN);
        bench.device ().pressButton (VirtualPush1Device.IN);
        bench.device ().releaseButton (VirtualPush1Device.IN);
        bench.device ().pressPad (0, 0, 100);
        bench.device ().releasePad (0, 0);
        final List<int[]> rawInput = bench.capturedDeviceInput ();
        if (rawInput.size () != 4 || rawInput.get (0)[0] != 0xB0
                || rawInput.get (0)[1] != VirtualPush1Device.IN || rawInput.get (0)[2] != 127
                || rawInput.get (1)[2] != 0 || rawInput.get (2)[1] != 36
                || rawInput.get (2)[2] != 100 || rawInput.get (3)[0] != 0x80)
            throw new AssertionError ("Raw Push 1 MIDI input delivery/order regression");
        if (received.size () != 2 || received.get (0)[1] != 36 || received.get (0)[2] != 100
                || received.get (1)[0] != 0x80)
            throw new AssertionError ("Note callback delivery regression");
        if (!buttonEvents.equals (List.of (ButtonEvent.DOWN, ButtonEvent.UP)))
            throw new AssertionError ("MIDI input did not trigger the bound hardware button");

        expectInvalid (() -> bench.inject (0xF0, 0, 0));
        expectInvalid (() -> bench.inject (0xB0, 128, 0));

        final String lcd = "F0 47 7F 15 18 00 45 00 "
            + "20 ".repeat (67) + "20 F7";
        bench.injectSysex (lcd);
        if (receivedSysex.size () != 1 || !receivedSysex.get (0).equals (lcd)
                || bench.capturedDeviceSysex ().size () != 1 || !bench.capturedDeviceSysex ().get (0).equals (lcd))
            throw new AssertionError ("SysEx input delivery/monitor capture regression");

        final int inputCountBeforeOutput = received.size ();
        bench.output ().sendCC (49, 3);
        bench.output ().sendCCEx (15, 49, 4);
        bench.output ().sendCCEx (0, 50, 5);
        bench.output ().sendNote (36, 100);
        bench.output ().sendNoteEx (15, 37, 101);
        bench.output ().sendNoteEx (0, 36, 100);
        bench.output ().sendNoteEx (10, 36, 17);
        bench.output ().sendNoteEx (14, 38, 23);
        bench.output ().sendPitchbend (0, 64);
        bench.output ().sendPitchbend (15, 1, 65);
        bench.output ().sendSysex (lcd);
        bench.output ().sendSysex (hexToBytes (lcd));
        // Startup/pressure-mode SysEx shares the manufacturer prefix but is
        // not an LCD row and must not be decoded as one.
        bench.output ().sendSysex ("F0 47 7F 15 5C 00 01 00 F7");
        bench.output ().sendSysex ("F0 47 7F 15 04 00 08 00 0F 00 08 00 04 00 F7");
        final int [] padRgb = bench.device ().getPadRgb (0, 0);
        if (bench.device ().getCCLedValue (49, 15) != 4 || bench.device ().getCCLedChannel (49) != 15
                || bench.device ().getCCLedValue (50, 0) != 5
                || bench.device ().getNoteLedValue (36, 0) != 100
                || bench.device ().getNoteLedValue (36, 10) != 17
                || bench.device ().getNoteLedValue (37, 15) != 101
                || bench.device ().getNoteLedValue (38, 14) != 23
                || bench.device ().getLcdRow (0).length () != 68
                || padRgb[0] != 240 || padRgb[1] != 128 || padRgb[2] != 64)
            throw new AssertionError ("MIDI output channel separation or Push 1 LED/LCD routing regression");
        if (received.size () != inputCountBeforeOutput)
            throw new AssertionError ("Extension MIDI output leaked back into the physical MIDI input callback");
        final List<String> sent = bench.capturedOutput ();
        if (sent.size () != 14 || !sent.get (0).startsWith ("sendCC ")
                || !sent.get (10).startsWith ("sendSysex ") || !sent.get (11).startsWith ("sendSysex ")
                || !sent.get (12).startsWith ("sendSysex ") || !sent.get (13).startsWith ("sendSysex "))
            throw new AssertionError ("MIDI output capture regression");

        System.out.println ("Virtual Push 1 MIDI bench passed: "
            + received.size () + " input messages, " + receivedSysex.size ()
            + " SysEx input, " + sent.size () + " output messages.");
    }

    private static void expectInvalid (final Runnable action)
    {
        try { action.run (); }
        catch (final IllegalArgumentException expected) { return; }
        throw new AssertionError ("Invalid MIDI message was accepted");
    }
}
