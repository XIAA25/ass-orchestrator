package com.ass.genericrepositories;

import com.ass.domain.achievement.Prestige;
import com.ass.domain.leaderboard.LeaderboardScore;
import java.util.Collection;
import java.util.List;

public interface PrestigeCoreRepository {

    /** Every prestige of these players, oldest first. */
    List<Prestige> findByUserIds(Collection<Long> userIds);

    /** How many times each player prestiged; players who never did are left out. */
    List<LeaderboardScore> findScores();

    void save(Prestige prestige);
}
