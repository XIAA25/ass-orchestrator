package com.ass.genericrepositories;

import com.ass.domain.queue.FairnessCredit;
import java.util.Map;

/** The fair queue's credits: at most one per session, player and activity. Players without one have none. */
public interface FairnessCreditCoreRepository {

    /** The credits of every player who has one on the activity in the session, by user id. */
    Map<Long, FairnessCredit> findBySessionIdAndActivityId(long sessionId, long activityId);

    /** Every credit of the session, by activity id, then by user id. */
    Map<Long, Map<Long, FairnessCredit>> findBySessionId(long sessionId);

    /** Creates or replaces the player's credit on the activity in the session. */
    void save(long sessionId, long activityId, FairnessCredit fairnessCredit);
}
