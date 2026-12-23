package com.ass.entitymappers;

import com.ass.domain.gacha.Gift;
import com.ass.domain.gacha.GiftBuilder;
import com.ass.entities.GiftEntity;
import org.springframework.stereotype.Component;

@Component
public class GiftEntityMapper {

    public Gift toDomain(GiftEntity giftEntity) {
        return GiftBuilder.builder()
                .id(giftEntity.getId())
                .userId(giftEntity.getUserId())
                .kind(giftEntity.getKind())
                .amount(giftEntity.getAmount())
                .rarityId(giftEntity.getRarityId())
                .rarityName(giftEntity.getRarityName())
                .build();
    }

    /** A new row: gifts are never changed. */
    public GiftEntity toEntity(Gift gift) {
        return GiftEntity.builder()
                .userId(gift.userId())
                .kind(gift.kind())
                .amount(gift.amount())
                .rarityId(gift.rarityId())
                .build();
    }
}
