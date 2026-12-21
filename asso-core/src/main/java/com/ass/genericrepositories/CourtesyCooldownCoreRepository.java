package com.ass.genericrepositories;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

/** Courtesy cooldowns: until when a player cannot rejoin an activity's queue. At most one per player and activity. */
public interface CourtesyCooldownCoreRepository {

    /** The end of the player's cooldown on the activity, possibly already past. */
    Optional<Instant> findExpiry(long userId, long activityId);

    /** Starts (or restarts) the player's cooldown on the activity. */
    void save(long userId, long activityId, Instant expiresAt);

    /** Moves every cooldown end later by {@code duration}: time spent paused does not count. */
    void shiftAll(Duration duration);

    /** Removes every cooldown, e.g. when a session ends. */
    void deleteAll();
}
