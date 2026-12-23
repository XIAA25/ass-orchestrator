package com.ass.genericrepositories;

import com.ass.domain.achievement.AchievementUnlock;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;

public interface AchievementUnlockCoreRepository {

    List<AchievementUnlock> findByUserIds(Collection<Long> userIds);

    /** The levels at least one player has. */
    Set<Long> findUnlockedLevelIds();

    /** Each player's number of permanent achievements, by user id; players without any are left out. */
    Map<Long, Integer> countPermanentPerPlayer();

    void saveAll(List<AchievementUnlock> achievementUnlocks);
}
