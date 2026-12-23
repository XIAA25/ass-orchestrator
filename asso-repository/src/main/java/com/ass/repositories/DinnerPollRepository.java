package com.ass.repositories;

import com.ass.entities.DinnerPollEntity;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DinnerPollRepository extends JpaRepository<DinnerPollEntity, Long> {

    /** A PostgreSQL transaction-level advisory lock, as for the queues (see QueueEntryRepository). */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(:key)", nativeQuery = true)
    Integer lockWithAdvisoryLock(@Param("key") long key);

    @Query("select p from DinnerPollEntity p order by p.id desc limit 1")
    Optional<DinnerPollEntity> findLatest();

    List<DinnerPollEntity> findAllByFirstVoterIdIn(Collection<Long> userIds);
}
