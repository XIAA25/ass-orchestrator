package com.ass.repositories;

import com.ass.domain.leaderboard.LeaderboardScore;
import com.ass.domain.leaderboard.LeaderboardScoreBuilder;
import java.time.Instant;

/** What the queries behind the leaderboards return: one row per player. */
interface LeaderboardScoreRow {

    long getUserId();

    int getScore();

    Instant getReachedAt();

    default LeaderboardScore toDomain() {
        return LeaderboardScoreBuilder.builder()
                .userId(getUserId())
                .score(getScore())
                .reachedAt(getReachedAt())
                .build();
    }
}
