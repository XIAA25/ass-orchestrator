package com.ass.domain.leaderboard;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * What a leaderboard ranks a player by.
 *
 * @param score at least 1: players without any have no score
 * @param reachedAt when they got the last one, and so reached this number
 */
@RecordBuilder
public record LeaderboardScore(long userId, int score, Instant reachedAt) {}
