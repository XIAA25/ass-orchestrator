package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * One player's place in one activity's queue.
 *
 * @param position order among the WAITING entries of the activity (lower goes first); meaningless otherwise
 * @param skipCount turn offers skipped (or left to expire) since the player last accepted a turn
 * @param offerExpiresAt set while OFFERED
 * @param playStartedAt set while PLAYING
 */
@RecordBuilder
public record QueueEntry(
        Long id,
        long activityId,
        long userId,
        QueueEntryStatus status,
        int position,
        int skipCount,
        Instant offerExpiresAt,
        Instant playStartedAt) {}
