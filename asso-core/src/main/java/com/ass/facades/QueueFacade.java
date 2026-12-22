package com.ass.facades;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityOverview;
import com.ass.domain.queue.ActivityQueue;
import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.Board;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.QueueSettings;
import com.ass.domain.queue.QueueStatus;
import com.ass.domain.queue.SessionSummary;
import java.time.Instant;
import java.util.Collection;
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

    /**
     * Everything the main screen shows, in one read: every activity that is on with its queue, the pause, the
     * running session and the server's time. Its cost does not grow with the number of activities.
     *
     * @param userId who looks at it: the activities come in this player's own order
     */
    Board getBoard(long userId);

    /**
     * Replaces the order in which the player sees the activities on the board; an empty list goes back to sorted by
     * name. Activities without a place come last, sorted by name. Display only: it never decides who is offered a
     * seat.
     */
    void updateActivityOrder(long userId, List<Long> activityIds);

    QueueSettings getQueueSettings();

    /**
     * Admin: replaces the queue settings after validating them (settings spec S-D5). A change applies from the
     * next turn offer, cooldown or join.
     */
    QueueSettings updateQueueSettings(QueueSettings queueSettings);

    /** The queue of an activity that is on. */
    ActivityQueue getQueue(long activityId);

    /**
     * Joins the queue at the player's fair place. Their fairness count (cycles on this activity this session, plus
     * forgiven cycles) is first raised to at most the maximum catch-up behind the activity's pace (the highest
     * count reached on it this session); they then go in front of the first waiting player with a higher count,
     * never in front of a prioritized player.
     */
    ActivityQueue join(long activityId, long userId);

    /** Leaves while waiting, or declines a turn offer. Not allowed while playing (use done). */
    ActivityQueue leave(long activityId, long userId);

    /** Accepts a turn offer. If the player is playing on another activity, that play ends (switch). */
    ActivityQueue accept(long activityId, long userId);

    /** Skips a turn offer: behind the next waiting player who can take it, or out of the queue if nobody can. */
    ActivityQueue skip(long activityId, long userId);

    /** Ends the player's play; it counts as a cycle if it lasted at least the minimum cycle time. */
    ActivityQueue done(long activityId, long userId);

    QueueStatus getStatus();

    /**
     * Pauses every queue: all queue actions are refused, for admins too, and every timer stands still.
     * Pausing while paused changes nothing.
     */
    QueueStatus pause();

    /** Resumes the queues; timers continue where they stood. Resuming while running changes nothing. */
    QueueStatus resume();

    /** Admin: removes the player from the activity's queue; a play is ended and recorded as kicked. */
    ActivityQueue kick(long activityId, long userId);

    /**
     * For a ban: removes the player from every queue; a play is ended and recorded as kicked. Unlike a kick, allowed
     * while the queues are paused or no session runs. Keeps the queue lock until the caller's transaction ends.
     */
    void removeFromEveryQueue(long userId);

    /** Admin: adds the player to the queue like a join (fair place), ignoring their courtesy cooldown. */
    ActivityQueue add(long activityId, long userId);

    /**
     * Admin: makes the player play on the activity at once, on a free seat (or the one they were offered).
     * A play on another activity ends as a switch.
     */
    ActivityQueue setPlaying(long activityId, long userId);

    /**
     * Admin: moves a waiting player to the front of the queue (behind players already prioritized) for their
     * next turn. Players who join later are not placed in front of them. Changes no cycles or credit.
     */
    ActivityQueue prioritize(long activityId, long userId);

    /**
     * Admin: starts a session. Queue actions only work while a session runs. Refused while one already runs.
     */
    ArcadeSession startSession();

    /**
     * Admin: ends the running session and resets the queues for next time: every play ends (recorded as
     * {@code SESSION_ENDED}, counted if it reached the minimum cycle time), every queue is emptied, cooldowns
     * and a pause are cleared.
     */
    ArcadeSession endSession();

    /** Every session, newest first. */
    List<ArcadeSession> listSessions();

    SessionSummary getSessionSummary(long sessionId);

    /** The running session's totals so far. */
    SessionSummary getCurrentSessionSummary();

    /** These players' cycles and play time per activity, over all sessions; only the activities they have cycles on. */
    List<CycleTotals> sumCycles(Collection<Long> userIds);

    /** Like {@link #sumCycles}, for one player and only the cycles that ended after this moment. */
    List<CycleTotals> sumCyclesAfter(long userId, Instant after);
}
