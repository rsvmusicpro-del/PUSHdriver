// Copyright (c) 2026 PUSHdriver contributors
package io.pushdriver.bitwig;

import de.mossgrabers.framework.controller.IControllerSetup;

import com.bitwig.extension.controller.ControllerExtension;
import com.bitwig.extension.controller.ControllerExtensionDefinition;
import com.bitwig.extension.controller.api.ControllerHost;

/**
 * Push 1 extension lifecycle owned by PUSHdriver.
 *
 * The controller setup remains behind its current interface during the staged
 * migration, but DrivenByMoss' GenericControllerExtension is no longer in the
 * Push 1 runtime lifecycle path.
 */
public final class Push1ControllerExtension extends ControllerExtension
{
    private enum State { CREATED, INITIALIZED, EXITED }

    private final IControllerSetup<?, ?> setup;
    private final ControllerHost host;
    private State state = State.CREATED;

    public Push1ControllerExtension (final IControllerSetup<?, ?> setup,
            final ControllerExtensionDefinition definition, final ControllerHost host)
    {
        super (definition, host);
        this.setup = setup;
        this.host = host;
    }

    @Override
    public synchronized void init ()
    {
        if (this.state != State.CREATED)
            return;

        try
        {
            this.setup.init ();
            this.state = State.INITIALIZED;
        }
        catch (final RuntimeException | Error failure)
        {
            this.state = State.EXITED;
            try
            {
                this.setup.exit ();
            }
            catch (final RuntimeException | Error cleanupFailure)
            {
                if (cleanupFailure != failure)
                    failure.addSuppressed (cleanupFailure);
            }
            throw failure;
        }

        this.host.scheduleTask (() -> {
            synchronized (Push1ControllerExtension.this)
            {
                if (Push1ControllerExtension.this.state != State.INITIALIZED)
                    return;
                Push1ControllerExtension.this.setup.startup ();
                Push1ControllerExtension.this.host.println ("PUSHdriver ready. Select the Push User Port manually in Bitwig. Automatic MIDI discovery is disabled to prevent a duplicate Live Port instance.");
            }
        }, 1000);
    }

    @Override
    public synchronized void exit ()
    {
        if (this.state == State.EXITED)
            return;
        this.state = State.EXITED;
        this.setup.exit ();
    }

    @Override
    public synchronized void flush ()
    {
        if (this.state == State.INITIALIZED)
            this.setup.flush ();
    }
}
