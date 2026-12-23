package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.Gift;
import com.ass.domain.gacha.GiftBuilder;
import com.ass.domain.gacha.GiftKind;
import com.ass.entities.GiftEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GiftEntityMapperTest {

    @InjectMocks
    private GiftEntityMapper giftEntityMapper;

    @Test
    void itKeepsEveryFieldBothWays() {
        Gift gift = GiftBuilder.builder()
                .id(7L)
                .userId(4)
                .kind(GiftKind.CREATIONS)
                .amount(5)
                .rarityId(3L)
                .rarityName("Rare")
                .build();

        GiftEntity giftEntity = giftEntityMapper.toEntity(gift);
        // The database fills these in.
        giftEntity.setId(7L);
        giftEntity.setRarityName("Rare");

        assertThat(giftEntityMapper.toDomain(giftEntity)).isEqualTo(gift);
    }
}
