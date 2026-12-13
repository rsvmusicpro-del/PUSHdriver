import de.mossgrabers.framework.view.TrackStateStore;

/** Direct contract tests for the per-track Drum snapshot store. */
public final class TrackStateStoreTest
{
    private static void require (final boolean condition, final String message)
    {
        if (!condition)
            throw new AssertionError (message);
    }

    public static void main (final String [] args)
    {
        final TrackStateStore<String> states = new TrackStateStore<> ();

        require (states.restore (0) == null, "an unseen track must have no snapshot");
        states.save (0, "track A");
        states.save (1, "track B");
        states.save (2, "track C");

        require ("track A".equals (states.restore (0)), "track A snapshot was not retained");
        require ("track B".equals (states.restore (1)), "track B snapshot was not retained");
        require ("track C".equals (states.restore (2)), "track C snapshot was not retained");

        states.save (1, "updated B");
        require ("updated B".equals (states.restore (1)), "saving a track must replace its prior snapshot");
        require ("track A".equals (states.restore (0)), "updating B must not mutate A");
        require ("track C".equals (states.restore (2)), "updating B must not mutate C");

        states.save (-1, "invalid");
        states.save (3, null);
        require (states.restore (-1) == null, "negative track positions must be rejected");
        require (states.restore (3) == null, "null snapshots must not be stored");

        System.out.println ("TrackStateStoreTest passed.");
    }
}
