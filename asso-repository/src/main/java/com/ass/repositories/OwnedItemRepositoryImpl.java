package com.ass.repositories;

import com.ass.domain.gacha.OwnedItem;
import com.ass.domain.gacha.OwnedItemBuilder;
import com.ass.domain.leaderboard.LeaderboardScore;
import com.ass.entities.OwnedItemEntity;
import com.ass.entitymappers.GachaItemEntityMapper;
import com.ass.genericrepositories.OwnedItemCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class OwnedItemRepositoryImpl implements OwnedItemCoreRepository {

    @Autowired
    private OwnedItemRepository ownedItemRepository;

    @Autowired
    private GachaItemEntityMapper gachaItemEntityMapper;

    @Override
    public List<OwnedItem> findByUserId(long userId) {
        return ownedItemRepository.findWithItemByUserId(userId).stream()
                .map(row -> OwnedItemBuilder.builder()
                        .item(gachaItemEntityMapper.toDomain(row.getItem()))
                        .unlockedAt(row.getUnlockedAt())
                        .build())
                .toList();
    }

    @Override
    public Set<Long> findItemIdsByUserId(long userId) {
        return ownedItemRepository.findItemIdsByUserId(userId);
    }

    @Override
    public List<LeaderboardScore> findScores() {
        return ownedItemRepository.findScores().stream()
                .map(LeaderboardScoreRow::toDomain)
                .toList();
    }

    @Override
    public Set<Long> findDiscoveredItemIds() {
        return ownedItemRepository.findDiscoveredItemIds();
    }

    @Override
    public void add(long userId, Collection<Long> itemIds, Instant unlockedAt) {
        ownedItemRepository.saveAll(itemIds.stream()
                .map(itemId -> OwnedItemEntity.builder()
                        .userId(userId)
                        .itemId(itemId)
                        .unlockedAt(unlockedAt)
                        .build())
                .toList());
    }

    @Override
    public void deleteByItemId(long itemId) {
        ownedItemRepository.deleteByItemId(itemId);
    }
}
