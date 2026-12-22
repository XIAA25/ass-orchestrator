package com.ass.repositories;

import com.ass.entities.AchievementRuleEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AchievementRuleRepository extends JpaRepository<AchievementRuleEntity, Long> {

    /** A PostgreSQL transaction-level advisory lock, as for the queues (see QueueEntryRepository). */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(:key)", nativeQuery = true)
    Integer lockWithAdvisoryLock(@Param("key") long key);

    @Query("select r from AchievementRuleEntity r order by lower(r.name), r.id")
    List<AchievementRuleEntity> findAllOrderByName();
}
