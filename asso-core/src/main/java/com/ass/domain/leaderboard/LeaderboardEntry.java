package com.ass.domain.leaderboard;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A player on one of the leaderboards.
 *
 * @param rank 1 for the first; only players who reached the same number at the same moment share it
 * @param score how many they have of what the leaderboard counts
 */
@RecordBuilder
public record LeaderboardEntry(int rank, long userId, String username, int score) {}
