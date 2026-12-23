package com.ass.repositories;

import com.ass.entities.WaitingCreationEntity;
import com.ass.genericrepositories.WaitingCreationCoreRepository;
import com.ass.repositories.WaitingCreationRepository.RarityCount;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class WaitingCreationRepositoryImpl implements WaitingCreationCoreRepository {

    @Autowired
    private WaitingCreationRepository waitingCreationRepository;

    @Override
    public Map<Long, Integer> countByRarityId(long userId) {
        return toMap(waitingCreationRepository.countByRarity(userId));
    }

    @Override
    public Map<Long, Integer> countAllByRarityId() {
        return toMap(waitingCreationRepository.countAllByRarity());
    }

    @Override
    public void add(long userId, List<Long> rarityIds) {
        waitingCreationRepository.saveAll(rarityIds.stream()
                .map(rarityId -> WaitingCreationEntity.builder()
                        .userId(userId)
                        .rarityId(rarityId)
                        .build())
                .toList());
    }

    @Override
    public boolean removeOne(long userId, long rarityId) {
        Optional<WaitingCreationEntity> waitingCreationEntity =
                waitingCreationRepository.findFirstByUserIdAndRarityIdOrderById(userId, rarityId);
        waitingCreationEntity.ifPresent(waitingCreationRepository::delete);
        return waitingCreationEntity.isPresent();
    }

    @Override
    public void deleteByRarityIds(Collection<Long> rarityIds) {
        waitingCreationRepository.deleteByRarityIds(rarityIds);
    }

    private static Map<Long, Integer> toMap(List<RarityCount> counts) {
        return counts.stream().collect(Collectors.toMap(RarityCount::getRarityId, RarityCount::getCreations));
    }
}
