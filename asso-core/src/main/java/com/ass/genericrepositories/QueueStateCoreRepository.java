package com.ass.genericrepositories;

import java.time.Instant;
import java.util.Optional;

/** The global queue state: whether the queues are paused, and since when. */
public interface QueueStateCoreRepository {

    /** Empty while the queues run. */
    Optional<Instant> findPausedSince();

    /** Pauses the queues from {@code pausedSince}, or resumes them when it is null. */
    void setPausedSince(Instant pausedSince);
}
