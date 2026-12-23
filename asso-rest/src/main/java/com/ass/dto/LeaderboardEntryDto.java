package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param rank 1 for the first; only players who reached the same number at the same moment share it
 * @param score how many they have of what this leaderboard counts
 */
@RecordBuilder
public record LeaderboardEntryDto(int rank, long userId, String username, int score) {}
