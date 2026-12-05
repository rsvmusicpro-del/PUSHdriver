import de.mossgrabers.controller.ableton.push.command.trigger.PageLeftCommand;
import de.mossgrabers.framework.daw.IBrowser;

import java.lang.reflect.Proxy;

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

        final IBrowser refreshingBrowser = (IBrowser) Proxy.newProxyInstance (
                IBrowser.class.getClassLoader (), new Class<?> [] { IBrowser.class },
                (proxy, method, arguments) -> {
                    if ("getFilterColumnCount".equals (method.getName ()))
                        return 8;
                    if ("getSelectedFilterColumn".equals (method.getName ()))
                        return null;
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class)
                        return false;
                    if (resultType == int.class)
                        return 0;
                    if (resultType == long.class)
                        return 0L;
                    return null;
                });
        final boolean [] visible = { true, true, true, true, true, true, true, true };
        require (!PageLeftCommand.hasNextBrowserColumn (refreshingBrowser, visible),
                "a transiently missing selection must not advertise forward paging");
        require (!PageLeftCommand.hasPreviousBrowserColumn (refreshingBrowser, visible),
                "a transiently missing selection must not advertise backward paging");
        PageLeftCommand.moveBrowserColumn (refreshingBrowser, visible, true);
        System.out.println ("PageLeftBrowserNavigationTest: all checks passed.");
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }
}
