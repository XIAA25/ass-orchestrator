package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param rank 1 for the first; players with the same numbers share it */
@RecordBuilder
public record LeaderboardEntryDto(
        int rank, long userId, String username, int permanentAchievements, int timesPrestiged) {}
