// Copyright (c) 2026 PUSHdriver contributors
// This project-owned adapter keeps the Push 1 extension entry point separate
// from DrivenByMoss' generic extension lifecycle implementation.
package de.mossgrabers.bitwig.controller.ableton.push;

import de.mossgrabers.bitwig.framework.BitwigSetupFactory;
import de.mossgrabers.bitwig.framework.configuration.SettingsUIImpl;
import de.mossgrabers.bitwig.framework.daw.HostImpl;
import de.mossgrabers.bitwig.framework.extension.AbstractControllerExtensionDefinition;
import de.mossgrabers.controller.ableton.push.PushConfiguration;
import de.mossgrabers.controller.ableton.push.PushControllerDefinition;
import de.mossgrabers.controller.ableton.push.PushControllerSetup;
import de.mossgrabers.controller.ableton.push.controller.PushControlSurface;
import de.mossgrabers.framework.controller.IControllerSetup;
import io.pushdriver.bitwig.Push1ControllerExtension;

import com.bitwig.extension.controller.ControllerExtension;
import com.bitwig.extension.controller.api.ControllerHost;

/** PUSHdriver-owned Push 1 extension definition and lifecycle binding. */
public class Push1ControllerExtensionDefinition extends AbstractControllerExtensionDefinition<PushControlSurface, PushConfiguration>
{
    public Push1ControllerExtensionDefinition ()
    {
        super (new PushControllerDefinition (false));
    }

    /** Keep PUSHdriver as the sole product identity shown in Bitwig. */
    @Override
    public String getName ()
    {
        return "PUSHdriver";
    }

    @Override
    public ControllerExtension createInstance (final ControllerHost host)
    {
        return new Push1ControllerExtension (this.getControllerSetup (host), this, host);
    }

    @Override
    protected IControllerSetup<PushControlSurface, PushConfiguration> getControllerSetup (final ControllerHost host)
    {
        return new PushControllerSetup (new HostImpl (host), new BitwigSetupFactory (host), new SettingsUIImpl (host, host.getPreferences ()), new SettingsUIImpl (host, host.getDocumentState ()), false);
    }
}
