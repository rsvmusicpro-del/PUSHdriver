// Written by Jürgen Moßgraber - mossgrabers.de
// (c) 2017-2023
// Licensed under LGPLv3 - http://www.gnu.org/licenses/lgpl-3.0.txt

package de.mossgrabers.controller.ableton.push.command.trigger;

import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.framework.command.trigger.Direction;
import de.mossgrabers.framework.command.trigger.mode.CursorCommand;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.daw.data.bank.ISceneBank;
import de.mossgrabers.framework.featuregroup.IMode;
import de.mossgrabers.framework.mode.Modes;
import de.mossgrabers.framework.view.Views;


/**
 * Context-aware navigation for the four Push 1 arrow buttons.
 *
 * Horizontal arrows move by one item normally and by one bank page with Shift.
 * Vertical arrows move by one scene normally and by one scene-bank page with
 * Shift. The larger Scene Play bank is retained without changing this modifier
 * contract. Navigation is deliberately non-destructive: it never launches clips.
 *
 * @author J&uuml;rgen Mo&szlig;graber
 */
public class PushCursorCommand extends CursorCommand<PushControlSurface, PushConfiguration>
{
    private final ISceneBank sceneBank64;


    /**
     * Constructor.
     *
     * @param direction The direction of the pushed cursor arrow
     * @param model The model
     * @param surface The surface
     */
    public PushCursorCommand (final Direction direction, final IModel model, final PushControlSurface surface)
    {
        super (direction, model, surface, false);
        this.sceneBank64 = model.getSceneBank (64);
    }


    /** Scroll scenes up. */
    @Override
    protected void scrollUp ()
    {
        final ISceneBank sceneBank = this.getSceneBank ();
        if (this.surface.isShiftPressed ())
            sceneBank.selectPreviousPage ();
        else
            sceneBank.scrollBackwards ();
    }


    /** Scroll scenes down. */
    @Override
    protected void scrollDown ()
    {
        final ISceneBank sceneBank = this.getSceneBank ();
        if (this.surface.isShiftPressed ())
            sceneBank.selectNextPage ();
        else
            sceneBank.scrollForwards ();
    }


    /** Navigate horizontally in the active context. Session view owns its track cursor. */
    @Override
    protected void scrollLeft ()
    {
        if (this.isSessionView ())
        {
            final var trackBank = this.model.getCurrentTrackBank ();
            if (this.surface.isShiftPressed ())
                trackBank.selectPreviousPage ();
            else
                trackBank.selectPreviousItem ();
            return;
        }

        final IMode activeMode = this.surface.getModeManager ().getActive ();
        if (activeMode == null)
            return;

        if (this.surface.isShiftPressed ())
            activeMode.selectPreviousItemPage ();
        else
            activeMode.selectPreviousItem ();
    }


    /** Navigate horizontally in the active context. Session view owns its track cursor. */
    @Override
    protected void scrollRight ()
    {
        if (this.isSessionView ())
        {
            final var trackBank = this.model.getCurrentTrackBank ();
            if (this.surface.isShiftPressed ())
                trackBank.selectNextPage ();
            else
                trackBank.selectNextItem ();
            return;
        }

        final IMode activeMode = this.surface.getModeManager ().getActive ();
        if (activeMode == null)
            return;

        if (this.surface.isShiftPressed ())
            activeMode.selectNextItemPage ();
        else
            activeMode.selectNextItem ();
    }


    /** {@inheritDoc} */
    @Override
    protected ISceneBank getSceneBank ()
    {
        if (this.isScenePlay ())
            return this.sceneBank64;
        return this.model.getCurrentTrackBank ().getSceneBank ();
    }


    /** Keep arrow LEDs consistent with the active navigation granularity. */
    @Override
    protected void updateArrowStates ()
    {
        final ISceneBank sceneBank = this.getSceneBank ();
        final boolean pageNavigation = this.surface.isShiftPressed ();
        this.canScrollUp = pageNavigation
            ? sceneBank.canScrollPageBackwards ()
            : sceneBank.canScrollBackwards ();
        this.canScrollDown = pageNavigation
            ? sceneBank.canScrollPageForwards ()
            : sceneBank.canScrollForwards ();

        final boolean shiftPressed = this.surface.isShiftPressed ();
        if (this.isSessionView ())
        {
            final var trackBank = this.model.getCurrentTrackBank ();
            this.canScrollLeft = shiftPressed ? trackBank.canScrollPageBackwards () : trackBank.canScrollBackwards ();
            this.canScrollRight = shiftPressed ? trackBank.canScrollPageForwards () : trackBank.canScrollForwards ();
            return;
        }

        final IMode mode = this.surface.getModeManager ().getActive ();
        this.canScrollLeft = mode != null
            && (shiftPressed ? mode.hasPreviousItemPage () : mode.hasPreviousItem ());
        this.canScrollRight = mode != null
            && (shiftPressed ? mode.hasNextItemPage () : mode.hasNextItem ());
    }


    private boolean isSessionView ()
    {
        final var modeManager = this.surface.getModeManager ();
        // Browser and Device are modal overrides even when the Session view
        // remains visible. Otherwise the Session view owns horizontal track
        // navigation, independent of whichever non-modal mode was last active.
        return Views.isSessionView (this.surface.getViewManager ().getActiveID ())
            && !modeManager.isActive (Modes.BROWSER)
            && !modeManager.isActive (Modes.DEVICE_CHAINS)
            && !Modes.isDeviceMode (modeManager.getActiveID ());
    }


    private boolean isScenePlay ()
    {
        return this.surface.getViewManager ().isActive (Views.SCENE_PLAY);
    }
}
