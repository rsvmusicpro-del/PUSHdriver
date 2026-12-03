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
    public static boolean hasNextBrowserColumn (final IModel model, final PushControlSurface surface)
    {
        final IBrowser browser = model.getBrowser ();
        final int visibleCount = getVisibleBrowserColumnCount (browser, surface);
        return getVisibleBrowserColumnOffset (browser, surface) < Math.max (0, visibleCount - 7);
    }


    /**
     * Check whether the Push 1 Browser can expose another filter column to the left.
     */
    public static boolean hasPreviousBrowserColumn (final IModel model, final PushControlSurface surface)
    {
        return getVisibleBrowserColumnOffset (model.getBrowser (), surface) > 0;
    }


    /**
     * Move the Browser's selected filter column, which anchors the seven-column Push 1 viewport.
     */
    public static void moveBrowserColumn (final IModel model, final PushControlSurface surface, final boolean moveIn)
    {
        final IBrowser browser = model.getBrowser ();
        final int visibleCount = getVisibleBrowserColumnCount (browser, surface);
        final int maxOffset = Math.max (0, visibleCount - 7);
        final int currentOffset = getVisibleBrowserColumnOffset (browser, surface);
        final int targetOffset = moveIn ? Math.min (maxOffset, currentOffset + 1) : Math.max (0, currentOffset - 1);
        if (targetOffset == currentOffset)
            return;

        final boolean [] visible = surface.getConfiguration ().getBrowserDisplayFilter ();
        int visibleIndex = 0;
        int targetColumn = -1;
        for (int i = 0; i < browser.getFilterColumnCount () && i < visible.length; i++)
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

        IBrowserColumn selected = browser.getSelectedFilterColumn ();
        if (selected == null)
            return;
        while (selected.getIndex () < targetColumn)
        {
            browser.selectNextFilterColumn ();
            selected = browser.getSelectedFilterColumn ();
            if (selected == null)
                return;
        }
        while (selected.getIndex () > targetColumn)
        {
            browser.selectPreviousFilterColumn ();
            selected = browser.getSelectedFilterColumn ();
            if (selected == null)
                return;
        }
    }


    private static int getVisibleBrowserColumnCount (final IBrowser browser, final PushControlSurface surface)
    {
        final boolean [] visible = surface.getConfiguration ().getBrowserDisplayFilter ();
        int count = 0;
        for (int i = 0; i < browser.getFilterColumnCount () && i < visible.length; i++)
        {
            if (visible[i])
                count++;
        }
        return count;
    }


    private static int getVisibleBrowserColumnOffset (final IBrowser browser, final PushControlSurface surface)
    {
        final IBrowserColumn selected = browser.getSelectedFilterColumn ();
        if (selected == null)
            return 0;
        final boolean [] visible = surface.getConfiguration ().getBrowserDisplayFilter ();
        final int selectedIndex = selected.getIndex ();
        int offset = 0;
        for (int i = 0; i < selectedIndex && i < browser.getFilterColumnCount () && i < visible.length; i++)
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
                moveBrowserColumn (this.model, this.surface, true);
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

        if (viewManager.isActive (Views.SESSION))
        {
            if (event == ButtonEvent.DOWN)
                this.model.getCurrentTrackBank ().selectPreviousPage ();
            return;
        }

        final var activeView = viewManager.getActive ();
        if (activeView instanceof final AbstractSequencerView<?, ?> sequencerView)
            sequencerView.onLeft (event);
    }
}
