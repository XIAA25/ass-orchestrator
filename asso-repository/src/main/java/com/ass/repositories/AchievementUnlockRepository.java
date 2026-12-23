package com.ass.repositories;

import com.ass.entities.AchievementUnlockEntity;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AchievementUnlockRepository extends JpaRepository<AchievementUnlockEntity, Long> {

    @Query("select u from AchievementUnlockEntity u where u.userId in :userIds")
    List<AchievementUnlockEntity> findAllByUserIds(@Param("userIds") Collection<Long> userIds);

    @Query("select distinct u.levelId from AchievementUnlockEntity u")
    Set<Long> findUnlockedLevelIds();

    // One row per player: user id, number of permanent achievements.
    @Query("select u.userId, count(u) from AchievementUnlockEntity u where u.run is null group by u.userId")
    List<Object[]> countPermanentPerPlayer();
}
