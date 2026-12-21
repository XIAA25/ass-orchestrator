package com.ass.repositories;

import com.ass.entities.PlayEntity;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayRepository extends JpaRepository<PlayEntity, Long> {

    // One row per player and activity: user id, activity id, number of cycles, total seconds.
    @Query("select p.userId, p.activityId, count(p), sum(p.playedSeconds) from PlayEntity p"
            + " where p.sessionId = :sessionId and p.counted = true group by p.userId, p.activityId")
    List<Object[]> sumCountedPlaysOfSession(@Param("sessionId") long sessionId);
}
