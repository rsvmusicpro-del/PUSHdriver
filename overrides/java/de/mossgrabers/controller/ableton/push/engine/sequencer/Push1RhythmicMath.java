// Copyright (c) 2026 PUSHdriver contributors
package de.mossgrabers.controller.ableton.push.engine.sequencer;

/**
 * Exact rational arithmetic for the fixed Push sequencer resolutions.
 *
 * The returned value intentionally preserves the framework's floor-to-whole-
 * beat page-length contract; it only removes floating-point representation
 * from the calculation.
 */
public final class Push1RhythmicMath
{
    private static final int [] NUMERATORS = {1, 2, 1, 1, 1, 1, 1, 1};
    private static final int [] DENOMINATORS = {1, 3, 2, 3, 4, 6, 8, 12};

    private Push1RhythmicMath () { }

    /**
     * Calculate floor(stepCount * resolution) using exact integer arithmetic.
     *
     * @param stepCount Number of displayed sequencer steps
     * @param resolutionIndex DrivenByMoss resolution index (0..7)
     * @return The mathematical floor, matching AbstractSequencerView's contract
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
