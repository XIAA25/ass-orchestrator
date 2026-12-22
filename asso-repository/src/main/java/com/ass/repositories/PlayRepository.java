package com.ass.repositories;

import com.ass.entities.PlayEntity;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PlayRepository extends JpaRepository<PlayEntity, Long> {

    // One row per player: user id, number of cycles.
    @Query("select p.userId, count(p) from PlayEntity p"
            + " where p.sessionId = :sessionId and p.activityId = :activityId and p.counted = true group by p.userId")
    List<Object[]> countCountedPlaysPerPlayer(@Param("sessionId") long sessionId, @Param("activityId") long activityId);

    // One row per player and activity: user id, activity id, number of cycles, total seconds.
    @Query("select p.userId, p.activityId, count(p), sum(p.playedSeconds) from PlayEntity p"
            + " where p.sessionId = :sessionId and p.counted = true group by p.userId, p.activityId")
    List<Object[]> sumCountedPlaysOfSession(@Param("sessionId") long sessionId);

    // The same columns, over all sessions.
    @Query("select p.userId, p.activityId, count(p), sum(p.playedSeconds) from PlayEntity p"
            + " where p.userId in :userIds and p.counted = true group by p.userId, p.activityId")
    List<Object[]> sumCountedPlaysOfUsers(@Param("userIds") Collection<Long> userIds);

    // The same columns, for one player and only what ended after a moment.
    @Query("select p.userId, p.activityId, count(p), sum(p.playedSeconds) from PlayEntity p"
            + " where p.userId = :userId and p.endedAt > :after and p.counted = true group by p.userId, p.activityId")
    List<Object[]> sumCountedPlaysOfUserAfter(@Param("userId") long userId, @Param("after") Instant after);
}
