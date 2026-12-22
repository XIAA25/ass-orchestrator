package com.ass.repositories;

import com.ass.entities.QueueSettingsEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QueueSettingsRepository extends JpaRepository<QueueSettingsEntity, Long> {

    @Query("select s from QueueSettingsEntity s order by s.id")
    List<QueueSettingsEntity> findAllInOrder();
}
