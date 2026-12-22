import de.mossgrabers.controller.ableton.push.controller.Push1RelativeValueChanger;

/**
 * Exhaustive Push 1 relative-encoder decoding and repeated-motion semantics.
 *
 * Push 1 encoder CC values are signed 7-bit two's complement: 0 is no movement,
 * 1..63 increase, and 64..127 decrease. Repeated equal deltas are real ticks,
 * not duplicate packets to suppress.
 */
public final class Push1EncoderRelativeTest
{
    private Push1EncoderRelativeTest () { }

    public static void main (final String [] args)
    {
        final Push1RelativeValueChanger changer = new Push1RelativeValueChanger (1024, 10);

        for (int encoded = 0; encoded <= 127; encoded++)
        {
            final int expected = encoded < 64 ? encoded : encoded - 128;
            if (changer.decode (encoded) != expected)
                throw new AssertionError ("Wrong two's-complement decode for " + encoded);
            if (changer.encode (expected) != encoded)
                throw new AssertionError ("Relative encoder round-trip failed for " + encoded);
            if (changer.isIncrease (encoded) != (expected > 0))
                throw new AssertionError ("Wrong direction classification for " + encoded);
        }

        // DrivenByMoss also routes host-resolution values through decode()
        // (e.g. TempoCommand.isIncrease(1023)); they must remain in-domain.
        changer.decode (1023);
        assertInvalidDecode (changer, -65);
        assertInvalidDecode (changer, 1024);

        // Bitwig can pass an already-decoded signed relative delta to decode().
        // Negative values in the Push 1 two's-complement delta range must remain
        // valid and must move the parameter in the negative direction.
        // Verify the entire signed delta domain against its equivalent raw MIDI byte.
        // This catches off-by-one errors at both ends, not just the common -1 tick.
        for (int delta = -64; delta < 0; delta++)
        {
            final int wireValue = 128 + delta;
            if (changer.decode (delta) != delta)
                throw new AssertionError ("Signed delta was not preserved: " + delta);
            if (changer.encode (delta) != wireValue)
                throw new AssertionError ("Signed delta did not encode to its MIDI byte: " + delta);
            if (changer.changeValue (delta, 512) != changer.changeValue (wireValue, 512))
                throw new AssertionError ("Signed delta differs from equivalent MIDI byte: " + delta);
            if (changer.changeValue (delta, 512) >= 512)
                throw new AssertionError ("Negative signed delta did not decrement parameter: " + delta);
            if (changer.isIncrease (delta))
                throw new AssertionError ("Negative signed delta classified as increase: " + delta);
        }

        if (changer.decode (0) != 0 || changer.changeValue (0, 512) != 512)
            throw new AssertionError ("Zero-delta encoder event must be a no-op");

        // Same byte repeated is not a duplicate: each packet represents a new
        // physical detent, and all deltas must accumulate.
        int value = 512;
        for (int i = 0; i < 32; i++)
            value = changer.changeValue (1, value);
        if (value != 864)
            throw new AssertionError ("Repeated +1 encoder ticks were lost: " + value);

        final int onePositiveTick = changer.changeValue (1, 512);
        final int oneNegativeTick = changer.changeValue (127, 512);
        if (onePositiveTick - 512 != 512 - oneNegativeTick)
            throw new AssertionError ("Positive and negative encoder sensitivity rounding is asymmetric");

        // A 0.95 sensitivity multiplier creates an exact +/-9.5 tie.
        // Rounding the absolute parameter value with Math.round biases the
        // negative direction because Java rounds half values toward +infinity.
        changer.setSensitivity (-5);
        final int fractionalPositive = changer.changeValue (1, 512);
        final int fractionalNegative = changer.changeValue (127, 512);
        if (fractionalPositive - 512 != 512 - fractionalNegative)
            throw new AssertionError ("Fractional encoder sensitivity rounded positive and negative ties differently");
        if (fractionalPositive != 522 || fractionalNegative != 502)
            throw new AssertionError ("Fractional encoder tie did not round symmetrically away from zero");
        changer.setSensitivity (100);
        if (changer.changeValue (1, 512) != 612)
            throw new AssertionError ("Maximum encoder sensitivity did not apply the documented 10x scale");
        changer.setSensitivity (-100);
        if (changer.changeValue (1, 512) != 513)
            throw new AssertionError ("Minimum encoder sensitivity did not apply the documented 0.1x scale");
        changer.setSensitivity (1.0);

        assertInvalidSensitivitySetter (changer, -100.01);
        assertInvalidSensitivitySetter (changer, 100.01);
        assertInvalidSensitivitySetter (changer, Double.NaN);
        assertInvalidSensitivitySetter (changer, Double.POSITIVE_INFINITY);
        assertInvalidSensitivityArgument (changer, Double.NaN);
        assertInvalidSensitivityArgument (changer, Double.NEGATIVE_INFINITY);

        value = 512;
        for (int i = 0; i < 32; i++)
            value = changer.changeValue (127, value);
        if (value != 160)
            throw new AssertionError ("Repeated -1 encoder ticks were lost: " + value);

        if (changer.changeValue (63, 1000) != 1023)
            throw new AssertionError ("Positive encoder saturation escaped parameter range");
        if (changer.changeValue (65, 5) != 0)
            throw new AssertionError ("Negative encoder saturation escaped parameter range");

        // Fast-turn deltas are intentionally larger than slow-turn deltas;
        // don't collapse them to a one-step event.
        if (changer.changeValue (8, 512) - 512 <= changer.changeValue (1, 512) - 512)
            throw new AssertionError ("Encoder acceleration magnitude was discarded");

        assertInvalidEncode (changer, -65);
        assertInvalidEncode (changer, 64);

        System.out.println ("Push 1 relative encoder passed: all 128 wire values decoded, host-resolution values preserved, repeated ticks accumulated, zero ignored, acceleration and bounds preserved, sensitivity domain enforced.");
    }

    private static void assertInvalidDecode (final Push1RelativeValueChanger changer, final int value)
    {
        try
        {
            changer.decode (value);
            throw new AssertionError ("Out-of-range host value was accepted: " + value);
        }
        catch (final IllegalArgumentException expected)
        {
            // Expected: reject values outside the configured host value domain.
        }
    }

    private static void assertInvalidEncode (final Push1RelativeValueChanger changer, final int value)
    {
        try
        {
            changer.encode (value);
            throw new AssertionError ("Out-of-range Push 1 encoder delta was accepted: " + value);
        }
        catch (final IllegalArgumentException expected)
        {
            // Expected: Push 1's signed 7-bit delta range is [-64, 63].
        }
    }

    private static void assertInvalidSensitivitySetter (final Push1RelativeValueChanger changer, final double sensitivity)
    {
        try
        {
            changer.setSensitivity (sensitivity);
            throw new AssertionError ("Out-of-range encoder sensitivity was accepted: " + sensitivity);
        }
        catch (final IllegalArgumentException expected)
        {
            // Expected: the public contract restricts sensitivity to finite [-100, 100].
        }
    }

    private static void assertInvalidSensitivityArgument (final Push1RelativeValueChanger changer, final double sensitivity)
    {
        try
        {
            changer.calcKnobChange (1, sensitivity);
            throw new AssertionError ("Invalid explicit encoder sensitivity was accepted: " + sensitivity);
        }
        catch (final IllegalArgumentException expected)
        {
            // Expected: reject NaN and infinity instead of silently turning them into a zero delta.
        }
    }
}
