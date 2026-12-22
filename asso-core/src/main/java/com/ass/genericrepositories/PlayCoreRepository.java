package com.ass.genericrepositories;

import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.Play;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface PlayCoreRepository {

    void saveAll(List<Play> plays);

    /** Each player's number of counted plays (cycles) on the activity in the session, by user id. */
    Map<Long, Integer> countCountedPlaysPerPlayer(long sessionId, long activityId);

    /** The session's counted plays, summed per player and activity. */
    List<CycleTotals> sumCountedPlaysOfSession(long sessionId);

    /** All these players' counted plays ever, summed per player and activity. */
    List<CycleTotals> sumCountedPlaysOfUsers(Collection<Long> userIds);

    /** The player's counted plays that ended after this moment, summed per activity. */
    List<CycleTotals> sumCountedPlaysOfUserAfter(long userId, Instant after);
}
