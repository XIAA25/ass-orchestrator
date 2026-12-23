package com.ass.repositories;

import com.ass.domain.achievement.Prestige;
import com.ass.domain.leaderboard.LeaderboardScore;
import com.ass.entitymappers.PrestigeEntityMapper;
import com.ass.genericrepositories.PrestigeCoreRepository;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class PrestigeRepositoryImpl implements PrestigeCoreRepository {

    @Autowired
    private PrestigeRepository prestigeRepository;

    @Autowired
    private PrestigeEntityMapper prestigeEntityMapper;

    @Override
    public List<Prestige> findByUserIds(Collection<Long> userIds) {
        return prestigeRepository.findAllByUserIds(userIds).stream()
                .map(prestigeEntityMapper::toDomain)
                .toList();
    }

    @Override
    public List<LeaderboardScore> findScores() {
        return prestigeRepository.findScores().stream()
                .map(LeaderboardScoreRow::toDomain)
                .toList();
    }

    @Override
    public void save(Prestige prestige) {
        prestigeRepository.save(prestigeEntityMapper.toEntity(prestige));
    }
}
