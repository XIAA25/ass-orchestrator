package com.ass.repositories;

import com.ass.entities.CourtesyCooldownEntity;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CourtesyCooldownRepository extends JpaRepository<CourtesyCooldownEntity, Long> {

    @Query("select c from CourtesyCooldownEntity c where c.userId = :userId and c.activityId = :activityId")
    Optional<CourtesyCooldownEntity> findByUserIdAndActivityId(
            @Param("userId") long userId, @Param("activityId") long activityId);

    // make_interval takes fractional seconds, so millisecond precision is kept.
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(
            value = "UPDATE queue_cooldown SET expires_at = expires_at + make_interval(secs => :seconds)",
            nativeQuery = true)
    int shiftAllBySeconds(@Param("seconds") double seconds);
}
