package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** A player's counted plays on one activity during a session: cycles and play time. */
@RecordBuilder
public record PlayerCycleTotalsDto(
        long userId, String username, long activityId, String activityName, int cycles, long playedSeconds) {}
