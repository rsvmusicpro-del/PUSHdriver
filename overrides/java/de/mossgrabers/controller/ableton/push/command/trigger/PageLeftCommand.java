// Written by PUSHdriver maintainers.
// Licensed under the same LGPL-3.0 terms as the pinned DrivenByMoss sources.

package de.mossgrabers.controller.ableton.push.command.trigger;

import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.mode.device.DeviceParamsMode;
import de.mossgrabers.framework.command.core.AbstractTriggerCommand;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.daw.IBrowser;
import de.mossgrabers.framework.daw.data.IBrowserColumn;
import de.mossgrabers.framework.featuregroup.IMode;
import de.mossgrabers.framework.featuregroup.ViewManager;
import de.mossgrabers.framework.mode.Modes;
import de.mossgrabers.framework.utils.ButtonEvent;
import de.mossgrabers.framework.view.Views;
import de.mossgrabers.framework.view.sequencer.AbstractSequencerView;


/** Push 1 In control: delegate navigation to the active upstream mode. */
public class PageLeftCommand extends AbstractTriggerCommand<PushControlSurface, PushConfiguration>
{
    /**
     * Check whether the Push 1 Browser can expose another filter column to the right.
     */
    public static boolean hasNextBrowserColumn (final IBrowser browser, final boolean [] visible)
    {
        if (browser == null || visible == null)
            return false;
        final int columnCount = Math.max (0, browser.getFilterColumnCount ());
        final int visibleCount = getVisibleBrowserColumnCount (visible, columnCount);
        final int offset = getVisibleBrowserColumnOffset (browser, visible, columnCount);
        return offset >= 0 && offset < Math.max (0, visibleCount - 7);
    }


    /**
     * Check whether the Push 1 Browser can expose another filter column to the left.
     */
    public static boolean hasPreviousBrowserColumn (final IBrowser browser, final boolean [] visible)
    {
        if (browser == null || visible == null)
            return false;
        return getVisibleBrowserColumnOffset (browser, visible, Math.max (0, browser.getFilterColumnCount ())) > 0;
    }


    /**
     * Move the Browser's selected filter column, which anchors the seven-column Push 1 viewport.
     */
    public static void moveBrowserColumn (final IBrowser browser, final boolean [] visible, final boolean moveIn)
    {
        if (browser == null || visible == null)
            return;

        // Snapshot the host's column count once. Browser refreshes can change
        // the live count between API calls; one bounded snapshot prevents an
        // index from being computed against a different generation of columns.
        final int columnCount = Math.max (0, browser.getFilterColumnCount ());
        final int visibleCount = getVisibleBrowserColumnCount (visible, columnCount);
        final int maxOffset = Math.max (0, visibleCount - 7);
        // Read the host selection once and use that same object/index for
        // both viewport arithmetic and the first navigation decision. This
        // avoids a redundant host query and prevents two different refresh
        // generations from being mixed in one button gesture.
        IBrowserColumn selected = browser.getSelectedFilterColumn ();
        if (selected == null)
            return;
        int selectedIndex = selected.getIndex ();
        final int currentOffset = getVisibleBrowserColumnOffset (selectedIndex, visible, columnCount);
        if (currentOffset < 0)
            return;
        final int targetOffset = moveIn ? Math.min (maxOffset, currentOffset + 1) : Math.max (0, currentOffset - 1);
        if (targetOffset == currentOffset)
            return;

        int visibleIndex = 0;
        int targetColumn = -1;
        for (int i = 0; i < columnCount && i < visible.length; i++)
        {
            if (!visible[i])
                continue;
            if (visibleIndex == targetOffset)
            {
                targetColumn = i;
                break;
            }
            visibleIndex++;
        }
        if (targetColumn < 0)
            return;

        // Bound the number of moves and stop if the host makes no progress;
        // never let a navigation callback spin indefinitely.
        final int maxAttempts = columnCount;
        for (int attempt = 0; selectedIndex != targetColumn && attempt < maxAttempts; attempt++)
        {
            if (selectedIndex < 0 || selectedIndex >= columnCount)
                return;
            if (selectedIndex < targetColumn)
                browser.selectNextFilterColumn ();
            else
                browser.selectPreviousFilterColumn ();
            selected = browser.getSelectedFilterColumn ();
            if (selected == null)
                return;
            final int nextIndex = selected.getIndex ();
            if (nextIndex == selectedIndex)
                return;
            selectedIndex = nextIndex;
        }
    }


    private static int getVisibleBrowserColumnCount (final boolean [] visible, final int columnCount)
    {
        int count = 0;
        for (int i = 0; i < columnCount && i < visible.length; i++)
        {
            if (visible[i])
                count++;
        }
        return count;
    }


    private static int getVisibleBrowserColumnOffset (final IBrowser browser, final boolean [] visible, final int columnCount)
    {
        return getVisibleBrowserColumnOffset (browser.getSelectedFilterColumn (), visible, columnCount);
    }


    private static int getVisibleBrowserColumnOffset (final IBrowserColumn selected, final boolean [] visible, final int columnCount)
    {
        return selected == null ? -1 : getVisibleBrowserColumnOffset (selected.getIndex (), visible, columnCount);
    }


    private static int getVisibleBrowserColumnOffset (final int selectedIndex, final boolean [] visible, final int columnCount)
    {
        // A selected but hidden column has no valid position in the Push 1
        // viewport. Treat it as transient/inconsistent host state rather than
        // mapping it to the preceding visible column and paging in the wrong direction.
        if (selectedIndex < 0 || selectedIndex >= columnCount || selectedIndex >= visible.length || !visible[selectedIndex])
            return -1;
        int offset = 0;
        for (int i = 0; i < selectedIndex; i++)
        {
            if (visible[i])
                offset++;
        }
        return offset;
    }


    public PageLeftCommand (final IModel model, final PushControlSurface surface)
    {
        super (model, surface);
    }


    /** {@inheritDoc} */
    @Override
    public void execute (final ButtonEvent event, final int velocity)
    {
        final ViewManager viewManager = this.surface.getViewManager ();
        final var modeManager = this.surface.getModeManager ();
        final IMode activeMode = modeManager.getActive ();

        if (modeManager.isActive (Modes.BROWSER))
        {
            if (event == ButtonEvent.DOWN)
                moveBrowserColumn (this.model.getBrowser (), this.surface.getConfiguration ().getBrowserDisplayFilter (), true);
            return;
        }

        if (modeManager.isActive (Modes.DEVICE_CHAINS))
            return;

        if (modeManager.isActive (Modes.DEVICE_PARAMS) && activeMode instanceof final DeviceParamsMode deviceParamsMode)
        {
            if (event == ButtonEvent.DOWN)
            {
                if (deviceParamsMode.isShowDevices ())
                    deviceParamsMode.selectNextItem ();
                else
                    deviceParamsMode.selectNextItemPage ();
            }
            return;
        }

        if (Modes.isDeviceMode (modeManager.getActiveID ()))
        {
            if (event == ButtonEvent.DOWN && activeMode != null)
                activeMode.selectNextItemPage ();
            return;
        }

        if (Views.isSessionView (viewManager.getActiveID ()))
        {
            if (event == ButtonEvent.DOWN)
                this.model.getCurrentTrackBank ().selectNextPage ();
            return;
        }


        final var activeView = viewManager.getActive ();
        if (activeView instanceof final AbstractSequencerView<?, ?> sequencerView)
            sequencerView.onRight (event);
    }
}
