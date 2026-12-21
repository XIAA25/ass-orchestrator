package com.ass.repositories;

import com.ass.domain.queue.FairnessCredit;
import com.ass.entities.FairnessCreditEntity;
import com.ass.entitymappers.FairnessCreditEntityMapper;
import com.ass.genericrepositories.FairnessCreditCoreRepository;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class FairnessCreditRepositoryImpl implements FairnessCreditCoreRepository {

    @Autowired
    private FairnessCreditRepository fairnessCreditRepository;

    @Autowired
    private FairnessCreditEntityMapper fairnessCreditEntityMapper;

    @Override
    public Map<Long, FairnessCredit> findBySessionIdAndActivityId(long sessionId, long activityId) {
        return fairnessCreditRepository.findBySessionIdAndActivityId(sessionId, activityId).stream()
                .map(fairnessCreditEntityMapper::toDomain)
                .collect(Collectors.toMap(FairnessCredit::userId, Function.identity()));
    }

    @Override
    public Map<Long, Map<Long, FairnessCredit>> findBySessionId(long sessionId) {
        Map<Long, Map<Long, FairnessCredit>> credits = new HashMap<>();
        for (FairnessCreditEntity fairnessCreditEntity : fairnessCreditRepository.findBySessionId(sessionId)) {
            credits.computeIfAbsent(fairnessCreditEntity.getActivityId(), activityId -> new HashMap<>())
                    .put(fairnessCreditEntity.getUserId(), fairnessCreditEntityMapper.toDomain(fairnessCreditEntity));
        }
        return credits;
    }

    @Override
    public void save(long sessionId, long activityId, FairnessCredit fairnessCredit) {
        // Reuses the player's row for this session and activity, if any: one credit per session, player and activity.
        FairnessCreditEntity fairnessCreditEntity = fairnessCreditRepository
                .findBySessionIdAndActivityIdAndUserId(sessionId, activityId, fairnessCredit.userId())
                .orElseGet(() -> FairnessCreditEntity.builder()
                        .sessionId(sessionId)
                        .activityId(activityId)
                        .build());
        fairnessCreditEntityMapper.copyToEntity(fairnessCredit, fairnessCreditEntity);
        fairnessCreditRepository.save(fairnessCreditEntity);
    }
}
