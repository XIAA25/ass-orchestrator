package com.ass.repositories;

import com.ass.domain.achievement.AchievementUnlock;
import com.ass.entitymappers.AchievementUnlockEntityMapper;
import com.ass.genericrepositories.AchievementUnlockCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class AchievementUnlockRepositoryImpl implements AchievementUnlockCoreRepository {

    @Autowired
    private AchievementUnlockRepository achievementUnlockRepository;

    @Autowired
    private AchievementUnlockEntityMapper achievementUnlockEntityMapper;

    @Override
    public List<AchievementUnlock> findByUserIds(Collection<Long> userIds) {
        return achievementUnlockRepository.findAllByUserIds(userIds).stream()
                .map(achievementUnlockEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Set<Long> findUnlockedLevelIds() {
        return achievementUnlockRepository.findUnlockedLevelIds();
    }

    @Override
    public Map<Long, Integer> countPermanentPerPlayer() {
        return achievementUnlockRepository.countPermanentPerPlayer().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> ((Long) row[1]).intValue()));
    }

    @Override
    public List<AchievementUnlock> findUnseen(long userId) {
        return achievementUnlockRepository.findUnseen(userId).stream()
                .map(achievementUnlockEntityMapper::toDomain)
                .toList();
    }

    @Override
    public void markSeen(long userId, long lastUnlockId, Instant seenAt) {
        achievementUnlockRepository.markSeen(userId, lastUnlockId, seenAt);
    }

    @Override
    public void saveAll(List<AchievementUnlock> achievementUnlocks) {
        achievementUnlockRepository.saveAll(achievementUnlocks.stream()
                .map(achievementUnlockEntityMapper::toEntity)
                .toList());
    }
}
