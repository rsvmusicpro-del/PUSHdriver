import de.mossgrabers.controller.ableton.push.command.trigger.PageLeftCommand;

/** Regression checks for host refreshes that temporarily expose no Browser state. */
public final class PageLeftBrowserNavigationTest
{
    private PageLeftBrowserNavigationTest () { }

    public static void main (final String [] args)
    {
        require (!PageLeftCommand.hasNextBrowserColumn (null, null),
                "missing Browser state must not advertise forward navigation");
        require (!PageLeftCommand.hasPreviousBrowserColumn (null, null),
                "missing Browser state must not advertise backward navigation");
        PageLeftCommand.moveBrowserColumn (null, null, true);
        PageLeftCommand.moveBrowserColumn (null, null, false);
        System.out.println ("PageLeftBrowserNavigationTest: all checks passed.");
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }
}
