package com.ass.repositories;

import com.ass.domain.gacha.Gift;
import com.ass.entitymappers.GiftEntityMapper;
import com.ass.genericrepositories.GiftCoreRepository;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class GiftRepositoryImpl implements GiftCoreRepository {

    @Autowired
    private GiftRepository giftRepository;

    @Autowired
    private GiftEntityMapper giftEntityMapper;

    @Override
    public void add(Gift gift) {
        giftRepository.save(giftEntityMapper.toEntity(gift));
    }

    @Override
    public List<Gift> findUnseen(long userId) {
        return giftRepository.findUnseen(userId).stream()
                .map(giftEntityMapper::toDomain)
                .toList();
    }

    @Override
    public void markSeen(long userId, long lastGiftId, Instant seenAt) {
        giftRepository.markSeen(userId, lastGiftId, seenAt);
    }

    @Override
    public void deleteByRarityIds(Collection<Long> rarityIds) {
        giftRepository.deleteByRarityIds(rarityIds);
    }
}
