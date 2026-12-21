package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/** A player's counted plays on one activity, summed: the number of cycles and their play time. */
@RecordBuilder
public record CycleTotals(long userId, long activityId, int cycles, long playedSeconds) {}
