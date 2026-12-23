package com.ass.repositories;

import com.ass.domain.achievement.Prestige;
import com.ass.entitymappers.PrestigeEntityMapper;
import com.ass.genericrepositories.PrestigeCoreRepository;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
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
    public Map<Long, Integer> countPerPlayer() {
        return prestigeRepository.countPerPlayer().stream()
                .collect(Collectors.toMap(row -> (Long) row[0], row -> ((Long) row[1]).intValue()));
    }

    @Override
    public void save(Prestige prestige) {
        prestigeRepository.save(prestigeEntityMapper.toEntity(prestige));
    }
}
