import de.mossgrabers.controller.ableton.push.command.trigger.PageLeftCommand;
import de.mossgrabers.framework.daw.IBrowser;
import de.mossgrabers.framework.daw.data.IBrowserColumn;
import java.lang.reflect.Proxy;

/** Regression checks for host refreshes that temporarily expose inconsistent Browser state. */
public final class PageLeftBrowserNavigationTest
{
    private PageLeftBrowserNavigationTest () { }

    public static void main (final String [] args)
    {
        require (!PageLeftCommand.hasNextBrowserColumn (null, null), "missing Browser state must not advertise forward navigation");
        require (!PageLeftCommand.hasPreviousBrowserColumn (null, null), "missing Browser state must not advertise backward navigation");
        PageLeftCommand.moveBrowserColumn (null, null, true);
        PageLeftCommand.moveBrowserColumn (null, null, false);

        final IBrowser refreshingBrowser = (IBrowser) Proxy.newProxyInstance (
                IBrowser.class.getClassLoader (), new Class<?> [] { IBrowser.class },
                (proxy, method, arguments) -> {
                    if ("getFilterColumnCount".equals (method.getName ())) return 8;
                    if ("getSelectedFilterColumn".equals (method.getName ())) return null;
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    return null;
                });
        final boolean [] visible = { true, true, true, true, true, true, true, true };
        require (!PageLeftCommand.hasNextBrowserColumn (refreshingBrowser, visible), "missing selection must not advertise forward paging");
        require (!PageLeftCommand.hasPreviousBrowserColumn (refreshingBrowser, visible), "missing selection must not advertise backward paging");
        PageLeftCommand.moveBrowserColumn (refreshingBrowser, visible, true);
        verifySelectionSnapshotPreventsWrongDirection (visible);
        verifyHiddenSelectionIsNotMappedToViewport (visible);
        System.out.println ("PageLeftBrowserNavigationTest: all checks passed.");
    }

    /** Simulate a host refresh changing the selected index between successive reads. */
    private static void verifySelectionSnapshotPreventsWrongDirection (final boolean [] visible)
    {
        final int [] selectedIndex = { 0 }, selectedReads = { 0 }, nextCalls = { 0 }, previousCalls = { 0 };
        final IBrowserColumn selectedColumn = (IBrowserColumn) Proxy.newProxyInstance (
                IBrowserColumn.class.getClassLoader (), new Class<?> [] { IBrowserColumn.class },
                (proxy, method, arguments) -> {
                    if ("getIndex".equals (method.getName ()))
                        return selectedIndex[0];
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    return null;
                });
        final IBrowser browser = (IBrowser) Proxy.newProxyInstance (
                IBrowser.class.getClassLoader (), new Class<?> [] { IBrowser.class },
                (proxy, method, arguments) -> {
                    if ("getFilterColumnCount".equals (method.getName ())) return 8;
                    if ("getSelectedFilterColumn".equals (method.getName ()))
                    {
                        selectedReads[0]++;
                        return selectedColumn;
                    }
                    if ("selectNextFilterColumn".equals (method.getName ()))
                    {
                        nextCalls[0]++;
                        selectedIndex[0] = 1;
                        return null;
                    }
                    if ("selectPreviousFilterColumn".equals (method.getName ())) { previousCalls[0]++; return null; }
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    return null;
                });
        PageLeftCommand.moveBrowserColumn (browser, visible, true);
        require (selectedReads[0] == 2,
            "one Browser gesture must reuse its initial selected-column snapshot instead of querying it twice");
        require (nextCalls[0] == 1, "the current selection snapshot must advance toward the target exactly once");
        require (previousCalls[0] == 0, "a transient index change must not issue a command in the wrong direction");
    }


    /** A hidden selected column has no viewport offset and must not trigger paging. */
    private static void verifyHiddenSelectionIsNotMappedToViewport (final boolean [] ignored)
    {
        final int [] nextCalls = { 0 }, previousCalls = { 0 };
        final IBrowserColumn hiddenColumn = (IBrowserColumn) Proxy.newProxyInstance (
                IBrowserColumn.class.getClassLoader (), new Class<?> [] { IBrowserColumn.class },
                (proxy, method, arguments) -> {
                    if ("getIndex".equals (method.getName ())) return 4;
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    return null;
                });
        final IBrowser browser = (IBrowser) Proxy.newProxyInstance (
                IBrowser.class.getClassLoader (), new Class<?> [] { IBrowser.class },
                (proxy, method, arguments) -> {
                    if ("getFilterColumnCount".equals (method.getName ())) return 9;
                    if ("getSelectedFilterColumn".equals (method.getName ())) return hiddenColumn;
                    if ("selectNextFilterColumn".equals (method.getName ())) { nextCalls[0]++; return null; }
                    if ("selectPreviousFilterColumn".equals (method.getName ())) { previousCalls[0]++; return null; }
                    final Class<?> resultType = method.getReturnType ();
                    if (resultType == boolean.class) return false;
                    if (resultType == int.class) return 0;
                    if (resultType == long.class) return 0L;
                    return null;
                });
        final boolean [] visibleColumns = { true, true, true, true, false, true, true, true, true };
        require (!PageLeftCommand.hasNextBrowserColumn (browser, visibleColumns), "hidden selection must not advertise forward paging");
        require (!PageLeftCommand.hasPreviousBrowserColumn (browser, visibleColumns), "hidden selection must not advertise backward paging");
        PageLeftCommand.moveBrowserColumn (browser, visibleColumns, false);
        require (nextCalls[0] == 0, "hidden selection must not advance the Browser");
        require (previousCalls[0] == 0, "hidden selection must not reverse the Browser");
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition) throw new AssertionError (message);
    }
}
