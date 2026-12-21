package com.ass.genericrepositories;

import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.Play;
import java.util.List;

public interface PlayCoreRepository {

    void saveAll(List<Play> plays);

    /** The session's counted plays, summed per player and activity. */
    List<CycleTotals> sumCountedPlaysOfSession(long sessionId);
}
