package de.mossgrabers.framework.view;

import java.util.HashMap;
import java.util.Map;

/**
 * Small per-track snapshot store shared by Push drum views.
 *
 * @param <T> The immutable state snapshot associated with a track
 */
public final class TrackStateStore<T>
{
    private final Map<Integer, T> states = new HashMap<> ();


    /**
     * Save a snapshot for a global track position.
     *
     * @param trackPosition The global track position
     * @param state The state snapshot
     */
    public void save (final int trackPosition, final T state)
    {
        if (trackPosition >= 0 && state != null)
            this.states.put (Integer.valueOf (trackPosition), state);
    }


    /**
     * Get the snapshot for a global track position.
     *
     * @param trackPosition The global track position
     * @return The snapshot, or null if the track has not been visited
     */
    public T restore (final int trackPosition)
    {
        return trackPosition < 0 ? null : this.states.get (Integer.valueOf (trackPosition));
    }
}
