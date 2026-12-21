package com.ass.facades;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityQueue;
import java.util.List;

/**
 * The queue feature, as seen by the rest of the system. Implemented in asso-queue; callers never depend
 * on that module, so it can later become its own service behind this same interface.
 */
public interface QueueFacade {

    /** The activities that are on, sorted by name, with how many players are playing on each. */
    List<ActivityOverview> listEnabledActivities();

    /** Every activity, on or off, sorted by name. */
    List<Activity> listAllActivities();

    Activity getActivity(long id);

    /** Creates an activity that is on. The id and enabled flag of the argument are ignored. */
    Activity createActivity(Activity activity);

    /**
     * Replaces the name, capacity, minimum cycle time and on/off flag of an existing activity. Switching
     * it off empties its queue and ends its plays; a capacity change takes effect for the next turn offers.
     */
    Activity updateActivity(long id, Activity activity);

    /** The queue of an activity that is on. */
    ActivityQueue getQueue(long activityId);

    ActivityQueue join(long activityId, long userId);

    /** Leaves while waiting, or declines a turn offer. Not allowed while playing (use done). */
    ActivityQueue leave(long activityId, long userId);

    /** Accepts a turn offer. If the player is playing on another activity, that play ends (switch). */
    ActivityQueue accept(long activityId, long userId);

    /** Skips a turn offer: behind the next waiting player who can take it, or out of the queue if nobody can. */
    ActivityQueue skip(long activityId, long userId);

    /** Ends the player's play; it counts as a cycle if it lasted at least the minimum cycle time. */
    ActivityQueue done(long activityId, long userId);
}
