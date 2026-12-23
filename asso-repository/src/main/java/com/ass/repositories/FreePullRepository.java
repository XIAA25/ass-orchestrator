package com.ass.repositories;

import com.ass.entities.FreePullEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FreePullRepository extends JpaRepository<FreePullEntity, Long> {

    @Query("select coalesce(sum(f.amount), 0) from FreePullEntity f where f.userId = :userId")
    long sumAmounts(@Param("userId") long userId);
}
