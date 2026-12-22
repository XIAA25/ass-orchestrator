package com.ass.repositories;

import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.CycleTotalsBuilder;
import com.ass.domain.queue.Play;
import com.ass.entitymappers.PlayEntityMapper;
import com.ass.genericrepositories.PlayCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class PlayRepositoryImpl implements PlayCoreRepository {

    @Autowired
    private PlayRepository playRepository;

    @Autowired
    private PlayEntityMapper playEntityMapper;

    @Override
    public void saveAll(List<Play> plays) {
        playRepository.saveAll(plays.stream().map(playEntityMapper::toEntity).toList());
    }

    @Override
    public Map<Long, Integer> countCountedPlaysPerPlayer(long sessionId, long activityId) {
        Map<Long, Integer> cycles = new HashMap<>();
        for (Object[] row : playRepository.countCountedPlaysPerPlayer(sessionId, activityId)) {
            cycles.put((Long) row[0], ((Long) row[1]).intValue());
        }
        return cycles;
    }

    @Override
    public List<CycleTotals> sumCountedPlaysOfSession(long sessionId) {
        return toCycleTotals(playRepository.sumCountedPlaysOfSession(sessionId));
    }

    @Override
    public List<CycleTotals> sumCountedPlaysOfUsers(Collection<Long> userIds) {
        return toCycleTotals(playRepository.sumCountedPlaysOfUsers(userIds));
    }

    @Override
    public List<CycleTotals> sumCountedPlaysOfUserAfter(long userId, Instant after) {
        return toCycleTotals(playRepository.sumCountedPlaysOfUserAfter(userId, after));
    }

    private static List<CycleTotals> toCycleTotals(List<Object[]> rows) {
        return rows.stream()
                .map(row -> CycleTotalsBuilder.builder()
                        .userId((Long) row[0])
                        .activityId((Long) row[1])
                        .cycles(((Long) row[2]).intValue())
                        .playedSeconds((Long) row[3])
                        .build())
                .toList();
    }
}
