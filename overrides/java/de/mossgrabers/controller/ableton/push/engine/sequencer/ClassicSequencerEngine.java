// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

/** Push 1 classic note-sequencer state engine. */
public final class ClassicSequencerEngine extends AbstractSequencerEngine
{
    private boolean followPlayhead = true;

    @Override
    protected void onDeactivated ()
    {
        this.followPlayhead = true;
    }

    public synchronized boolean shouldFollowPlayhead ()
    {
        return this.isActive () && this.followPlayhead;
    }

    public synchronized void onManualPageNavigation ()
    {
        if (this.isActive ())
            this.followPlayhead = false;
    }

    public synchronized void onPageGesture (final int pressedPage, final int releasedPage, final int velocity,
            final boolean clipExists, final int stepsPerPage, final int currentStep)
    {
        // Only a valid page-release event may change the follow policy.
        // Ignore pad-down, malformed velocity and stale page callbacks.
        if (!this.isActive () || velocity != 0 || pressedPage < 0 || releasedPage < 0)
            return;
        if (releasedPage != pressedPage)
        {
            this.followPlayhead = true;
            return;
        }
        this.followPlayhead = clipExists && stepsPerPage > 0 && currentStep >= 0
                && currentStep / stepsPerPage == releasedPage;
    }

    public static int pageForStep (final int currentStep, final int stepsPerPage)
    {
        return currentStep < 0 || stepsPerPage <= 0 ? -1 : currentStep / stepsPerPage;
    }


    /**
     * Resolve a global step's column on a page without overflowing int arithmetic.
     *
     * @param step Global clip step
     * @param page Zero-based edit page
     * @param stepsPerPage Physical Push 1 page width
     * @return The zero-based page column, or -1 when the step is outside the page
     */
    public static int columnForStepOnPage (final int step, final int page, final int stepsPerPage)
    {
        if (step < 0 || page < 0 || stepsPerPage <= 0)
            return -1;

        final long pageStart = (long) page * stepsPerPage;
        final long column = (long) step - pageStart;
        return column >= 0 && column < stepsPerPage ? (int) column : -1;
    }


    /** Whether a global clip step belongs to the selected page. */
    public static boolean isStepOnPage (final int step, final int page, final int stepsPerPage)
    {
        return columnForStepOnPage (step, page, stepsPerPage) >= 0;
    }
}
