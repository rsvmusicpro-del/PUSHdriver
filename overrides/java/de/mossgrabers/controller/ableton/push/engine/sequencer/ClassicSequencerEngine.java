// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

/** Push 1 classic note-sequencer state engine. */
public final class ClassicSequencerEngine extends AbstractSequencerEngine
{
    /** The eight page indicators correspond to eight selectable loop pages. */
    public static final int PAGE_COUNT = 8;

    private boolean followPlayhead = true;
    private final boolean [] heldPagePads = new boolean [PAGE_COUNT];
    private int heldPageCount;
    private int firstPressedPage = -1;
    private int secondPressedPage = -1;
    private boolean invalidPageGesture;
    private boolean pageGestureCommitted;

    /** A loop range expressed in Bitwig beats. */
    public record LoopRange (double start, double length, double end)
    {
    }

    /**
     * Resolve the two-pad page gesture to the same loop range used by the
     * Push 1 drum sequencer: both selected pages are inclusive.
     *
     * @param firstPage First pressed page, zero-based
     * @param secondPage Second pressed page, zero-based
     * @param beatsPerPage Page duration in Bitwig beats
     * @return The selected loop range
     */
    public static LoopRange loopRangeForPages (final int firstPage, final int secondPage, final double beatsPerPage)
    {
        if (firstPage < 0 || firstPage >= PAGE_COUNT || secondPage < 0 || secondPage >= PAGE_COUNT
                || firstPage == secondPage || !Double.isFinite (beatsPerPage) || beatsPerPage <= 0)
            throw new IllegalArgumentException ("A loop requires two distinct Push 1 pages and a positive page duration");

        final int startPage = Math.min (firstPage, secondPage);
        final int endPage = Math.max (firstPage, secondPage) + 1;
        final double start = (double) startPage * beatsPerPage;
        final double end = (double) endPage * beatsPerPage;
        return new LoopRange (start, end - start, end);
    }

    /** A completed one-page selection or two-page loop gesture. */
    public record PageGesture (int firstPage, int secondPage)
    {
        public boolean isLoopGesture ()
        {
            return this.secondPage >= 0;
        }
    }

    @Override
    protected void onDeactivated ()
    {
        this.followPlayhead = true;
        this.resetPageGesture ();
    }


    /**
     * Collects page-pad press/release events and emits one gesture only after
     * both pads have been detected and the first release arrives, matching
     * DrumView's immediate loop update. Remaining releases are drained without
     * emitting another gesture; a one-pad tap still completes on its release.
     *
     * @param page Zero-based page pad
     * @param velocity MIDI velocity (zero means release)
     * @return A completed gesture, or null while the gesture is incomplete/invalid
     */
    public synchronized PageGesture onPagePadEvent (final int page, final int velocity)
    {
        if (!this.isActive () || page < 0 || page >= this.heldPagePads.length
                || velocity < 0 || velocity > 127)
            return null;

        if (velocity > 0)
        {
            if (this.heldPagePads[page] || this.pageGestureCommitted)
                return null;

            this.heldPagePads[page] = true;
            this.heldPageCount++;
            if (this.firstPressedPage < 0)
                this.firstPressedPage = page;
            else if (this.secondPressedPage < 0 && this.firstPressedPage != page)
                this.secondPressedPage = page;
            else if (this.firstPressedPage != page && this.secondPressedPage != page)
                this.invalidPageGesture = true;
            return null;
        }

        if (!this.heldPagePads[page])
            return null;

        this.heldPagePads[page] = false;
        this.heldPageCount--;

        // Drain the remaining release after an already committed loop. It
        // must never be interpreted as a second page tap/gesture.
        if (this.pageGestureCommitted)
        {
            if (this.heldPageCount == 0)
                this.resetPageGesture ();
            return null;
        }

        // As soon as a second distinct page has been pressed, commit on the
        // first Note-Off (regardless of which pad is released first). Keep the
        // remaining held-pad state until its Note-Off arrives so it cannot be
        // mistaken for a fresh tap or a second gesture.
        if (this.secondPressedPage >= 0 && !this.invalidPageGesture && !this.pageGestureCommitted)
        {
            this.pageGestureCommitted = true;
            return new PageGesture (this.firstPressedPage, this.secondPressedPage);
        }

        if (this.heldPageCount != 0)
            return null;

        final PageGesture result = this.invalidPageGesture || this.firstPressedPage < 0
                ? null : new PageGesture (this.firstPressedPage, this.secondPressedPage);
        this.resetPageGesture ();
        return result;
    }


    private void resetPageGesture ()
    {
        java.util.Arrays.fill (this.heldPagePads, false);
        this.heldPageCount = 0;
        this.firstPressedPage = -1;
        this.secondPressedPage = -1;
        this.invalidPageGesture = false;
        this.pageGestureCommitted = false;
    }

    public synchronized boolean shouldFollowPlayhead ()
    {
        return this.isActive () && this.followPlayhead;
    }

    public synchronized void onManualPageNavigation ()
    {
        if (this.isActive ())
        {
            this.followPlayhead = false;
            this.resetPageGesture ();
        }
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
