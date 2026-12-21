package com.ass.genericrepositories;

import com.ass.domain.queue.QueueEntry;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public interface QueueEntryCoreRepository {

    /**
     * Takes the single lock that serializes every change to queue state, held until the current
     * transaction ends. Must be the first database call of such a transaction (ADR-007).
     */
    void lockAllQueues();

    /** Every entry of every activity, waiting entries in queue order. */
    List<QueueEntry> findAll();

    /** The entries of one activity, waiting entries in queue order. */
    List<QueueEntry> findByActivityId(long activityId);

    Optional<QueueEntry> findByActivityIdAndUserId(long activityId, long userId);

    /** The turn offer that expired first, if any expired at or before {@code now}. */
    Optional<QueueEntry> findFirstExpiredOffer(Instant now);

    /** Number of PLAYING entries per activity id; activities nobody plays on are absent. */
    Map<Long, Integer> countPlayingByActivity();

    /** Inserts entries without an id and updates the others. */
    void saveAll(List<QueueEntry> queueEntries);

    void deleteAll(List<QueueEntry> queueEntries);

    /**
     * Moves every play start and turn-offer deadline later by {@code duration}: time spent paused does not
     * count. A bulk update: call it before loading any entry in the transaction.
     */
    void shiftTimers(Duration duration);
}
