// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

/** Thread-safe lifecycle foundation; generation changes invalidate deferred work. */
public abstract class AbstractSequencerEngine implements SequencerEngine
{
    private boolean active;
    private long generation;

    @Override
    public final synchronized ActivationToken activate ()
    {
        if (!this.active)
        {
            this.generation = Math.incrementExact (this.generation);
            this.active = true;
            try
            {
                this.onActivated ();
            }
            catch (final RuntimeException | Error failure)
            {
                // A failed activation must not leave a partially initialized
                // engine available to callbacks or a later idempotent activate.
                this.active = false;
                try
                {
                    this.generation = Math.incrementExact (this.generation);
                }
                catch (final ArithmeticException exhausted)
                {
                    failure.addSuppressed (exhausted);
                }
                // The activation hook may have acquired resources or mutated
                // feature-local state before failing. Give the engine one
                // idempotent cleanup opportunity without masking the cause.
                try
                {
                    this.onActivationFailed (failure);
                }
                catch (final RuntimeException | Error cleanupFailure)
                {
                    if (cleanupFailure != failure)
                        failure.addSuppressed (cleanupFailure);
                }
                throw failure;
            }
        }
        return new ActivationToken (this.generation);
    }

    @Override
    public final synchronized void deactivate ()
    {
        if (this.active)
        {
            // Invalidate callbacks before releasing feature-local resources.
            // Even if the generation counter is exhausted, cleanup must run:
            // inactive state alone makes every outstanding token unacceptable.
            this.active = false;
            ArithmeticException generationFailure = null;
            try
            {
                this.generation = Math.incrementExact (this.generation);
            }
            catch (final ArithmeticException exhausted)
            {
                generationFailure = exhausted;
            }

            try
            {
                this.onDeactivated ();
            }
            catch (final RuntimeException | Error cleanupFailure)
            {
                if (generationFailure == null)
                    throw cleanupFailure;
                if (cleanupFailure != generationFailure)
                    generationFailure.addSuppressed (cleanupFailure);
            }

            if (generationFailure != null)
                throw generationFailure;
        }
    }

    /** Called once when a new activation generation becomes active. */
    protected void onActivated () { }

    /**
     * Roll back partial initialization after {@link #onActivated()} fails.
     * The default delegates to the normal deactivation cleanup hook.
     *
     * @param failure The original activation failure
     */
    protected void onActivationFailed (final Throwable failure)
    {
        this.onDeactivated ();
    }

    /** Called after deactivation has invalidated the previous generation. */
    protected void onDeactivated () { }

    @Override
    public final synchronized boolean isActive () { return this.active; }

    @Override
    public final synchronized long generation () { return this.generation; }

    @Override
    public final synchronized boolean accepts (final ActivationToken token)
    {
        return token != null && this.active && token.generation () == this.generation;
    }
}
