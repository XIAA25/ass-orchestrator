package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityBuilder;
import com.ass.domain.gacha.RarityEffect;
import com.ass.entities.RarityEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RarityEntityMapperTest {

    @InjectMocks
    private RarityEntityMapper rarityEntityMapper;

    @Test
    void itKeepsEveryFieldBothWaysAndStoresThePlace() {
        Rarity rarity = RarityBuilder.builder()
                .id(5L)
                .name("Legendary")
                .color("#f0a020")
                .effect(RarityEffect.SHINE)
                .pullChance(500)
                .maxCreationChance(1600)
                .duplicateCoins(50)
                .build();
        RarityEntity rarityEntity = new RarityEntity();
        rarityEntity.setId(5L);

        rarityEntityMapper.copyToEntity(rarity, 4, rarityEntity);

        assertThat(rarityEntity.getPosition()).isEqualTo(4);
        assertThat(rarityEntityMapper.toDomain(rarityEntity)).isEqualTo(rarity);
    }
}
