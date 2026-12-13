import de.mossgrabers.bitwig.framework.daw.data.TrackUuidResolver;

import java.util.UUID;

/** Tests the isolated Bitwig track UUID reflection adapter with proxy fixtures. */
public final class TrackUuidResolverTest
{
    private static final UUID EXPECTED = UUID.fromString ("123e4567-e89b-12d3-a456-426614174000");

    public static final class TrackProxy
    {
        private final Object target;

        public TrackProxy (final Object target)
        {
            this.target = target;
        }

        public Object getTarget ()
        {
            return this.target;
        }
    }

    public static final class TargetWithUuid
    {
        public UUID getInternalId ()
        {
            return EXPECTED;
        }
    }

    public static final class TargetWithTwoUuids
    {
        public UUID getFirstId () { return EXPECTED; }
        public UUID getSecondId () { return EXPECTED; }
    }

    public static final class TargetWithoutUuid
    {
        public String getName () { return "Track"; }
    }

    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }

    public static void main (final String [] args)
    {
        require (EXPECTED.toString ().equals (TrackUuidResolver.resolve (new TrackProxy (new TargetWithUuid ()))),
            "resolver returns the complete UUID string");
        require (TrackUuidResolver.resolve (null) == null, "null proxy fails closed");
        require (TrackUuidResolver.resolve (new TrackProxy (null)) == null, "null target fails closed");
        require (TrackUuidResolver.resolve (new TrackProxy (new TargetWithoutUuid ())) == null,
            "missing UUID method fails closed");
        require (TrackUuidResolver.resolve (new TrackProxy (new TargetWithTwoUuids ())) == null,
            "ambiguous UUID methods fail closed");
        require (TrackUuidResolver.resolve (new Object ()) == null, "proxy without getTarget fails closed");
        System.out.println ("TrackUuidResolverTest passed.");
    }
}
