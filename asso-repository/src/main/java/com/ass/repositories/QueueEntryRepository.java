package com.ass.repositories;

import com.ass.domain.queue.QueueEntryStatus;
import com.ass.entities.QueueEntryEntity;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface QueueEntryRepository extends JpaRepository<QueueEntryEntity, Long> {

    /**
     * PostgreSQL transaction-level advisory lock on one fixed key: blocks until no other transaction holds
     * it, and is released automatically when the current transaction commits or rolls back. Taking it
     * again in the same transaction does not block. Selecting from the function returns one row, which
     * avoids mapping PostgreSQL's void type.
     */
    @Query(value = "SELECT 1 FROM pg_advisory_xact_lock(:key)", nativeQuery = true)
    Integer lockWithAdvisoryLock(@Param("key") long key);

    @Query("select e from QueueEntryEntity e order by e.activityId, e.position, e.id")
    List<QueueEntryEntity> findAllInQueueOrder();

    @Query("select e from QueueEntryEntity e where e.activityId = :activityId order by e.position, e.id")
    List<QueueEntryEntity> findByActivityIdInQueueOrder(@Param("activityId") long activityId);

    @Query("select e from QueueEntryEntity e where e.activityId = :activityId and e.userId = :userId")
    Optional<QueueEntryEntity> findByActivityIdAndUserId(
            @Param("activityId") long activityId, @Param("userId") long userId);

    @Query("select e from QueueEntryEntity e where e.status = :status and e.offerExpiresAt <= :now"
            + " order by e.offerExpiresAt, e.id")
    List<QueueEntryEntity> findOffersExpiredAt(@Param("status") QueueEntryStatus status, @Param("now") Instant now);

    @Query("select e.activityId, count(e) from QueueEntryEntity e where e.status = :status group by e.activityId")
    List<Object[]> countByActivityIdWithStatus(@Param("status") QueueEntryStatus status);

    // Null timestamps stay null (null + interval is null). make_interval takes fractional seconds.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            value = "UPDATE queue_entry SET play_started_at = play_started_at + make_interval(secs => :seconds),"
                    + " offer_expires_at = offer_expires_at + make_interval(secs => :seconds)",
            nativeQuery = true)
    int shiftTimersBySeconds(@Param("seconds") double seconds);
}
