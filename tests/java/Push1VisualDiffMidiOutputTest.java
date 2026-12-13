import de.mossgrabers.controller.ableton.push.controller.Push1VisualDiffMidiOutput;
import de.mossgrabers.framework.daw.midi.IMidiOutput;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/** Verifies visual diffing, retry semantics and isolation between MIDI output classes. */
public final class Push1VisualDiffMidiOutputTest
{
    private Push1VisualDiffMidiOutputTest () { }

    public static void main (final String [] args) throws Exception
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

        testLedIsNotBlockedByLcd (row0);
        testMusicalNoteIsNotBlockedByLcd (row0);
        testLcdIsNotBlockedByLed (row0);
        testFailedVisualSendIsRetried (row0);
        System.out.println ("Push 1 visual diff passed: state diff, independent LED/LCD dispatch, retry and critical SysEx passthrough.");
    }

    private static void testLedIsNotBlockedByLcd (final String row) throws Exception
    {
        final CountDownLatch lcdEntered = new CountDownLatch (1);
        final CountDownLatch releaseLcd = new CountDownLatch (1);
        final CountDownLatch ledSent = new CountDownLatch (1);
        final IMidiOutput raw = blockingOutput ("sendSysex", lcdEntered, releaseLcd, ledSent);
        final Push1VisualDiffMidiOutput output = new Push1VisualDiffMidiOutput (raw);
        final Thread lcd = new Thread (() -> output.sendSysex (row), "blocked-lcd");
        lcd.start ();
        await (lcdEntered, "LCD did not enter delegate");
        output.sendNoteEx (0, 36, 9);
        check (ledSent.getCount () == 0, "LED must pass while LCD delegate is blocked");
        releaseLcd.countDown ();
        lcd.join (2000);
        check (!lcd.isAlive (), "LCD worker did not finish");
    }

    private static void testMusicalNoteIsNotBlockedByLcd (final String row) throws Exception
    {
        final CountDownLatch lcdEntered = new CountDownLatch (1);
        final CountDownLatch releaseLcd = new CountDownLatch (1);
        final CountDownLatch noteSent = new CountDownLatch (1);
        final IMidiOutput raw = blockingOutput ("sendSysex", lcdEntered, releaseLcd, noteSent);
        final Push1VisualDiffMidiOutput output = new Push1VisualDiffMidiOutput (raw);
        final Thread lcd = new Thread (() -> output.sendSysex (row), "blocked-lcd-musical-note");
        lcd.start ();
        await (lcdEntered, "LCD did not enter delegate");
        // Channel 1 / note 60 is a musical note, not a Push pad LED address.
        output.sendNoteEx (1, 60, 100);
        check (noteSent.getCount () == 0, "musical note must pass while LCD delegate is blocked");
        releaseLcd.countDown ();
        lcd.join (2000);
        check (!lcd.isAlive (), "LCD worker did not finish");
    }

    private static void testLcdIsNotBlockedByLed (final String row) throws Exception
    {
        final CountDownLatch ledEntered = new CountDownLatch (1);
        final CountDownLatch releaseLed = new CountDownLatch (1);
        final CountDownLatch lcdSent = new CountDownLatch (1);
        final IMidiOutput raw = blockingOutput ("sendNoteEx", ledEntered, releaseLed, lcdSent);
        final Push1VisualDiffMidiOutput output = new Push1VisualDiffMidiOutput (raw);
        final Thread led = new Thread (() -> output.sendNoteEx (0, 36, 9), "blocked-led");
        led.start ();
        await (ledEntered, "LED did not enter delegate");
        output.sendSysex (row);
        check (lcdSent.getCount () == 0, "LCD must pass while LED delegate is blocked");
        releaseLed.countDown ();
        led.join (2000);
        check (!led.isAlive (), "LED worker did not finish");
    }

    private static IMidiOutput blockingOutput (final String blockedMethod, final CountDownLatch entered,
            final CountDownLatch release, final CountDownLatch otherSent)
    {
        final AtomicBoolean first = new AtomicBoolean (true);
        return (IMidiOutput) Proxy.newProxyInstance (IMidiOutput.class.getClassLoader (),
                new Class<?> [] {IMidiOutput.class}, (proxy, method, values) -> {
                    if (method.getName ().equals (blockedMethod) && first.compareAndSet (true, false))
                    {
                        entered.countDown ();
                        if (!release.await (2, TimeUnit.SECONDS))
                            throw new AssertionError ("Timed out waiting to release blocked MIDI send");
                    }
                    else if ((blockedMethod.equals ("sendSysex") && method.getName ().equals ("sendNoteEx"))
                            || (blockedMethod.equals ("sendNoteEx") && method.getName ().equals ("sendSysex")))
                        otherSent.countDown ();
                    return null;
                });
    }

    private static void testFailedVisualSendIsRetried (final String row)
    {
        final AtomicBoolean fail = new AtomicBoolean (true);
        final AtomicBoolean succeeded = new AtomicBoolean ();
        final IMidiOutput raw = (IMidiOutput) Proxy.newProxyInstance (IMidiOutput.class.getClassLoader (),
                new Class<?> [] {IMidiOutput.class}, (proxy, method, values) -> {
                    if (method.getName ().equals ("sendSysex") && fail.compareAndSet (true, false))
                        throw new IllegalStateException ("simulated transport failure");
                    if (method.getName ().equals ("sendSysex"))
                        succeeded.set (true);
                    return null;
                });
        final Push1VisualDiffMidiOutput output = new Push1VisualDiffMidiOutput (raw);
        try
        {
            output.sendSysex (row);
            throw new AssertionError ("Expected simulated transport failure");
        }
        catch (final IllegalStateException expected)
        {
            // Expected: failed send must not populate the visual cache.
        }
        output.sendSysex (row);
        check (succeeded.get (), "failed LCD frame must be retried");
    }

    private static void await (final CountDownLatch latch, final String message) throws InterruptedException
    {
        check (latch.await (2, TimeUnit.SECONDS), message);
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
