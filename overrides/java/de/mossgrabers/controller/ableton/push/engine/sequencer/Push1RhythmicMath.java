// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

/**
 * Exact rational arithmetic for the fixed Push sequencer resolutions.
 *
 * Resolution values are quarter-note beat durations. A visible Push 1 page
 * therefore has a potentially fractional duration; flooring it to whole beats
 * loses musical time for triplet grids and can collapse 1/32T to zero.
 */
public final class Push1RhythmicMath
{
    private static final int [] NUMERATORS = {1, 2, 1, 1, 1, 1, 1, 1};
    private static final int [] DENOMINATORS = {1, 3, 2, 3, 4, 6, 8, 12};

    private Push1RhythmicMath () { }

    /**
     * Calculate the exact rational page duration as a double in quarter-note beats.
     *
     * @param stepCount Number of displayed sequencer steps
     * @param resolutionIndex DrivenByMoss resolution index (0..7)
     * @return Page duration in Bitwig quarter-note beats
     */
    public static double pageLengthInBeats (final int stepCount, final int resolutionIndex)
    {
        if (stepCount <= 0)
            throw new IllegalArgumentException ("Step count must be positive: " + stepCount);
        if (resolutionIndex < 0 || resolutionIndex >= NUMERATORS.length)
            throw new IllegalArgumentException ("Resolution index outside [0,7]: " + resolutionIndex);

        return (double) stepCount * NUMERATORS[resolutionIndex] / DENOMINATORS[resolutionIndex];
    }

    /**
     * Preserve the pinned framework's whole-beat floor contract for callers
     * outside the classic Push 1 page/loop path (notably Poly Sequencer).
     *
     * @param stepCount Number of displayed sequencer steps
     * @param resolutionIndex DrivenByMoss resolution index (0..7)
     * @return The mathematical floor in whole beats
     */
    public static int floorPageLength (final int stepCount, final int resolutionIndex)
    {
        if (resolutionIndex < 0 || resolutionIndex >= NUMERATORS.length)
            throw new IllegalArgumentException ("Resolution index outside [0,7]: " + resolutionIndex);

        final long numerator = (long) stepCount * NUMERATORS[resolutionIndex];
        final long result = Math.floorDiv (numerator, DENOMINATORS[resolutionIndex]);
        return (int) Math.max (Integer.MIN_VALUE, Math.min (Integer.MAX_VALUE, result));
    }
}
