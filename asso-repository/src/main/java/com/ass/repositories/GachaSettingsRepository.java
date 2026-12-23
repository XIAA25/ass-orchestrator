package com.ass.repositories;

import com.ass.entities.GachaSettingsEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface GachaSettingsRepository extends JpaRepository<GachaSettingsEntity, Long> {

    @Query("select s from GachaSettingsEntity s order by s.id")
    List<GachaSettingsEntity> findAllInOrder();
}
