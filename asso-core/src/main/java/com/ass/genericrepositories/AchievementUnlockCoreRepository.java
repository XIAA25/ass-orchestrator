package com.ass.genericrepositories;

import com.ass.domain.achievement.AchievementUnlock;
import java.time.Instant;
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

    /** What the player has not seen yet, newest first. */
    List<AchievementUnlock> findUnseen(long userId);

    /** Marks this unlock of the player and every earlier one as seen; those already seen keep their time. */
    void markSeen(long userId, long lastUnlockId, Instant seenAt);

    void saveAll(List<AchievementUnlock> achievementUnlocks);
}
