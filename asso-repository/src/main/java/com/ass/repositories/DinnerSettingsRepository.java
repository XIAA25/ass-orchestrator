package com.ass.repositories;

import com.ass.entities.DinnerSettingsEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface DinnerSettingsRepository extends JpaRepository<DinnerSettingsEntity, Long> {

    @Query("select s from DinnerSettingsEntity s order by s.id")
    List<DinnerSettingsEntity> findAllInOrder();
}
