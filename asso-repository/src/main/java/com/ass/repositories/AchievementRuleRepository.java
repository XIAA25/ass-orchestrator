package com.ass.repositories;

import com.ass.entities.AchievementRuleEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AchievementRuleRepository extends JpaRepository<AchievementRuleEntity, Long> {

    @Query("select r from AchievementRuleEntity r order by lower(r.name), r.id")
    List<AchievementRuleEntity> findAllOrderByName();
}
