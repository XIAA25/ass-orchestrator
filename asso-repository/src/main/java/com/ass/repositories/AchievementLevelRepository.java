package com.ass.repositories;

import com.ass.entities.AchievementLevelEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AchievementLevelRepository extends JpaRepository<AchievementLevelEntity, Long> {

    @Query("select l from AchievementLevelEntity l order by l.threshold")
    List<AchievementLevelEntity> findAllOrderByThreshold();

    @Query("select l from AchievementLevelEntity l where l.ruleId = :ruleId order by l.threshold")
    List<AchievementLevelEntity> findAllByRuleId(@Param("ruleId") long ruleId);
}
