package com.ass.repositories;

import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.CycleTotalsBuilder;
import com.ass.domain.queue.Play;
import com.ass.entitymappers.PlayEntityMapper;
import com.ass.genericrepositories.PlayCoreRepository;
import java.util.List;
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
    public List<CycleTotals> sumCountedPlaysOfSession(long sessionId) {
        return playRepository.sumCountedPlaysOfSession(sessionId).stream()
                .map(row -> CycleTotalsBuilder.builder()
                        .userId((Long) row[0])
                        .activityId((Long) row[1])
                        .cycles(((Long) row[2]).intValue())
                        .playedSeconds((Long) row[3])
                        .build())
                .toList();
    }
}
