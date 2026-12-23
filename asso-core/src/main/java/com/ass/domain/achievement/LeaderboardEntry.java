package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param rank 1 for the first; players with the same numbers share it */
@RecordBuilder
public record LeaderboardEntry(int rank, long userId, String username, int permanentAchievements, int timesPrestiged) {}
