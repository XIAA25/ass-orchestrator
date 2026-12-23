package com.ass.repositories;

import com.ass.entities.AchievementUnlockEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AchievementUnlockRepository extends JpaRepository<AchievementUnlockEntity, Long> {

    @Query("select u from AchievementUnlockEntity u where u.userId in :userIds")
    List<AchievementUnlockEntity> findAllByUserIds(@Param("userIds") Collection<Long> userIds);

    @Query("select distinct u.levelId from AchievementUnlockEntity u")
    Set<Long> findUnlockedLevelIds();

    @Query(
            "select x.userId as userId, count(x) as score, max(x.unlockedAt) as reachedAt from AchievementUnlockEntity x where x.run is null"
                    + " group by x.userId")
    List<LeaderboardScoreRow> findPermanentScores();

    @Query("select u from AchievementUnlockEntity u where u.userId = :userId and u.seenAt is null order by u.id desc")
    List<AchievementUnlockEntity> findUnseen(@Param("userId") long userId);

    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("update AchievementUnlockEntity u set u.seenAt = :seenAt"
            + " where u.userId = :userId and u.id <= :lastUnlockId and u.seenAt is null")
    int markSeen(
            @Param("userId") long userId, @Param("lastUnlockId") long lastUnlockId, @Param("seenAt") Instant seenAt);
}
