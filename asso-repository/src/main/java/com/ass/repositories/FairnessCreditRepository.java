package com.ass.repositories;

import com.ass.entities.FairnessCreditEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FairnessCreditRepository extends JpaRepository<FairnessCreditEntity, Long> {

    @Query("select f from FairnessCreditEntity f where f.sessionId = :sessionId and f.activityId = :activityId")
    List<FairnessCreditEntity> findBySessionIdAndActivityId(
            @Param("sessionId") long sessionId, @Param("activityId") long activityId);

    @Query("select f from FairnessCreditEntity f where f.sessionId = :sessionId")
    List<FairnessCreditEntity> findBySessionId(@Param("sessionId") long sessionId);

    @Query("select f from FairnessCreditEntity f"
            + " where f.sessionId = :sessionId and f.activityId = :activityId and f.userId = :userId")
    Optional<FairnessCreditEntity> findBySessionIdAndActivityIdAndUserId(
            @Param("sessionId") long sessionId, @Param("activityId") long activityId, @Param("userId") long userId);
}
