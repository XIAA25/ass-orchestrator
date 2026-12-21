package com.ass.facades;

import com.ass.domain.queue.Activity;
import java.util.List;

/**
 * The queue feature, as seen by the rest of the system. Implemented in asso-queue; callers never depend
 * on that module, so it can later become its own service behind this same interface.
 */
public interface QueueFacade {

    /** The activities that are on, sorted by name. */
    List<Activity> listEnabledActivities();

    /** Every activity, on or off, sorted by name. */
    List<Activity> listAllActivities();

    Activity getActivity(long id);

    /** Creates an activity that is on. The id and enabled flag of the argument are ignored. */
    Activity createActivity(Activity activity);

    /** Replaces the name, capacity, minimum cycle time and on/off flag of an existing activity. */
    Activity updateActivity(long id, Activity activity);
}
