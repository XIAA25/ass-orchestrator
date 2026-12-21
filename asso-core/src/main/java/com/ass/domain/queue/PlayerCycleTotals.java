package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/** {@link CycleTotals} with the names to show. */
@RecordBuilder
public record PlayerCycleTotals(
        long userId, String username, long activityId, String activityName, int cycles, long playedSeconds) {}
