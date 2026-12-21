package com.ass.repositories;

import com.ass.entities.QueueStateEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface QueueStateRepository extends JpaRepository<QueueStateEntity, Long> {

    @Query("select s from QueueStateEntity s order by s.id limit 1")
    Optional<QueueStateEntity> findTheState();
}
