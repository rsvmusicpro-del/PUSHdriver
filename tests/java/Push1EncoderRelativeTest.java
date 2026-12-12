import de.mossgrabers.framework.controller.valuechanger.TwosComplementValueChanger;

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
        final TwosComplementValueChanger changer = new TwosComplementValueChanger (1024, 10);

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

        if (changer.decode (0) != 0 || changer.changeValue (0, 512) != 512)
            throw new AssertionError ("Zero-delta encoder event must be a no-op");

        // Same byte repeated is not a duplicate: each packet represents a new
        // physical detent, and all deltas must accumulate.
        int value = 512;
        for (int i = 0; i < 32; i++)
            value = changer.changeValue (1, value);
        if (value != 832)
            throw new AssertionError ("Repeated +1 encoder ticks were lost: " + value);

        value = 512;
        for (int i = 0; i < 32; i++)
            value = changer.changeValue (127, value);
        if (value != 192)
            throw new AssertionError ("Repeated -1 encoder ticks were lost: " + value);

        if (changer.changeValue (63, 1000) != 1023)
            throw new AssertionError ("Positive encoder saturation escaped parameter range");
        if (changer.changeValue (65, 5) != 0)
            throw new AssertionError ("Negative encoder saturation escaped parameter range");

        // Fast-turn deltas are intentionally larger than slow-turn deltas;
        // don't collapse them to a one-step event.
        if (changer.changeValue (8, 512) - 512 <= changer.changeValue (1, 512) - 512)
            throw new AssertionError ("Encoder acceleration magnitude was discarded");

        System.out.println ("Push 1 relative encoder passed: all 128 values decoded, repeated ticks accumulated, zero ignored, acceleration and bounds preserved.");
    }
}
