import de.mossgrabers.controller.ableton.push.controller.Push1VisualDiffMidiOutput;
import de.mossgrabers.framework.daw.midi.IMidiOutput;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

/** Verifies the Push 1 visual adapter suppresses only unchanged visual state. */
public final class Push1VisualDiffMidiOutputTest
{
    private Push1VisualDiffMidiOutputTest () { }

    public static void main (final String [] args)
    {
        final List<String> sent = new ArrayList<> ();
        final IMidiOutput raw = (IMidiOutput) Proxy.newProxyInstance (
                IMidiOutput.class.getClassLoader (), new Class<?> [] {IMidiOutput.class},
                (proxy, method, values) -> {
                    if (method.getName ().equals ("sendNoteEx"))
                        sent.add ("note:" + values[0] + ":" + values[1] + ":" + values[2]);
                    else if (method.getName ().equals ("sendSysex"))
                        sent.add ("sysex:" + values[0]);
                    return null;
                });
        final Push1VisualDiffMidiOutput output = new Push1VisualDiffMidiOutput (raw);

        output.sendNoteEx (0, 36, 5);
        output.sendNoteEx (0, 36, 5);
        output.sendNoteEx (0, 36, 6);
        output.sendNoteEx (10, 36, 5);
        output.sendNoteEx (1, 36, 5);
        check (count (sent, "note:") == 4, "only duplicate pad LED state is suppressed");

        final String row0 = "F0 47 7F 15 18 00 45 00 41 42 F7";
        final String row1 = "F0 47 7F 15 19 00 45 00 41 42 F7";
        output.sendSysex (row0);
        output.sendSysex (row0);
        output.sendSysex (row1);
        final String firmware = "F0 47 7F 15 5C 00 01 00 F7";
        output.sendSysex (firmware);
        output.sendSysex (firmware);
        check (count (sent, "sysex:") == 4, "LCD rows are diffed but firmware SysEx always passes");
        output.resetVisualState ();
        output.sendNoteEx (0, 36, 6);
        output.sendSysex (row0);
        check (count (sent, "note:") == 5 && count (sent, "sysex:") == 5,
                "visual cache invalidation forces full refresh");
        System.out.println ("Push 1 visual diff passed: pad LED state diff, independent blink channel, LCD row diff, critical SysEx passthrough and cache reset.");
    }

    private static int count (final List<String> values, final String prefix)
    {
        return (int) values.stream ().filter (value -> value.startsWith (prefix)).count ();
    }

    private static void check (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }
}
