package com.ass.domain.queue;

/** Where a player stands in one activity's queue. A player out of the queue has no entry at all. */
public enum QueueEntryStatus {
    /** In line. */
    WAITING,
    /** Holds a seat and must accept before the turn offer expires. */
    OFFERED,
    /** Accepted the turn and is playing; their play timer runs. */
    PLAYING
}
