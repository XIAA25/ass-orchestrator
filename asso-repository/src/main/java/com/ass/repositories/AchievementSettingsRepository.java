package com.ass.repositories;

import com.ass.entities.AchievementSettingsEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface AchievementSettingsRepository extends JpaRepository<AchievementSettingsEntity, Long> {

    @Query("select s from AchievementSettingsEntity s order by s.id")
    List<AchievementSettingsEntity> findAllInOrder();
}
