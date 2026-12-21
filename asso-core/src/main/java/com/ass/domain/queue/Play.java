package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * History of one finished play. Cycle counts and play-time totals are derived from the plays that
 * {@code counted}; a play shorter than the activity's minimum cycle time is kept but counts for nothing.
 */
@RecordBuilder
public record Play(
        Long id,
        long activityId,
        long userId,
        Instant startedAt,
        Instant endedAt,
        long playedSeconds,
        boolean counted,
        PlayEndReason endReason) {}
