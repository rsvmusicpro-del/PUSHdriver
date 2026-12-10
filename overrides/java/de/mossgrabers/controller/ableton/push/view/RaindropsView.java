// Copyright (c) 2026 PUSHdriver contributors
// Licensed under the same LGPL-3.0 terms as the adapted DrivenByMoss controller code.

package de.mossgrabers.controller.ableton.push.view;

import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.controller.ableton.push.engine.Push1PadGrid;
import de.mossgrabers.framework.daw.IModel;
import de.mossgrabers.framework.view.Views;
import de.mossgrabers.framework.view.sequencer.AbstractRaindropsView;


/**
 * Push 1 Raindrops view with strict physical pad-domain validation.
 *
 * The upstream implementation derives row and column directly from MIDI note
 * arithmetic. Generic MIDI dispatch can deliver notes outside the Push 1
 * 36–99 pad range, which must not clear or write unrelated clip rows.
 */
public class RaindropsView extends AbstractRaindropsView<PushControlSurface, PushConfiguration>
{
    public RaindropsView (final PushControlSurface surface, final IModel model)
    {
        super (Views.NAME_RAINDROPS, surface, model, true);
    }


    /** Reject non-pad notes and impossible MIDI velocities before clip mutation. */
    @Override
    public void onGridNote (final int note, final int velocity)
    {
        if (Push1PadGrid.indexForNote (note) < 0 || velocity < 1 || velocity > 127)
            return;

        super.onGridNote (note, velocity);
    }
}
