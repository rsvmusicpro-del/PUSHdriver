package de.mossgrabers.controller.ableton.push.controller;

import de.mossgrabers.framework.controller.valuechanger.TwosComplementValueChanger;

/**
 * Push 1's native relative rotary encoder value format.
 *
 * The hardware sends signed 7-bit two's-complement deltas: 0 is no movement,
 * 1..63 increase, and 64..127 decrease. Repeated equal values are separate
 * physical detents and must never be time-window deduplicated.
 */
public final class Push1RelativeValueChanger extends TwosComplementValueChanger
{
    public Push1RelativeValueChanger (final int upperBound, final int stepSize)
    {
        super (upperBound, stepSize);
    }

    /** {@inheritDoc} */
    @Override
    public void setSensitivity (final double sensitivity)
    {
        validateSensitivity (sensitivity);
        super.setSensitivity (sensitivity);
    }

    /** {@inheritDoc} */
    @Override
    public double calcKnobChange (final int control, final double sensitivity)
    {
        validateSensitivity (sensitivity);
        return super.calcKnobChange (control, sensitivity);
    }

    private static void validateSensitivity (final double sensitivity)
    {
        if (!Double.isFinite (sensitivity) || sensitivity < -100.0 || sensitivity > 100.0)
            throw new IllegalArgumentException ("Push 1 encoder sensitivity must be finite and in [-100, 100]: " + sensitivity);
    }

    /** {@inheritDoc} */
    @Override
    public int decode (final int control)
    {
        // Some Bitwig parameter callbacks deliver an already-decoded signed
        // relative delta (for example -1) instead of the original 7-bit MIDI
        // byte. Accept that signed domain as well as the host's non-negative
        // value domain; raw MIDI bytes are decoded by the same two's-complement
        // mapping in the superclass.
        if (control < -64 || control >= this.getUpperBound ())
            throw new IllegalArgumentException ("Push 1 relative encoder value is outside the supported range: " + control);
        return super.decode (control);
    }

    /** {@inheritDoc} */
    @Override
    public int encode (final int speed)
    {
        if (speed < -64 || speed > 63)
            throw new IllegalArgumentException ("Push 1 relative encoder delta must be in [-64, 63]: " + speed);
        return super.encode (speed);
    }

    /**
     * Apply relative movement with symmetric rounding and saturation.
     *
     * The generic base implementation truncates the final floating-point value
     * toward zero. That makes equal positive and negative deltas asymmetric
     * whenever sensitivity produces a fractional step (for example 10.9).
     */
    @Override
    public int changeValue (final int control, final int value, final double sensitivity, final int upperBound)
    {
        if (upperBound <= 0)
            throw new IllegalArgumentException ("Parameter upper bound must be positive: " + upperBound);

        final double change = this.calcKnobChange (control, sensitivity);
        // Round the signed delta, not the absolute parameter value. Math.round
        // rounds exact negative halves toward positive infinity, so applying it
        // after adding a negative fractional delta makes clockwise/counter-
        // clockwise movement asymmetric around integer parameter values.
        final long roundedChange = change >= 0 ? (long) Math.floor (change + 0.5)
            : (long) Math.ceil (change - 0.5);
        final long rounded = (long) value + roundedChange;
        return (int) Math.max (0L, Math.min (rounded, upperBound - 1L));
    }
}
