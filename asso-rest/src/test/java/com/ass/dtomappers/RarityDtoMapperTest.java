package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.RarityBuilder;
import com.ass.domain.gacha.RarityEffect;
import com.ass.domain.gacha.RarityOverviewBuilder;
import com.ass.dto.RarityDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class RarityDtoMapperTest {

    @InjectMocks
    private RarityDtoMapper rarityDtoMapper;

    @Test
    void itKeepsEveryField() {
        assertThat(rarityDtoMapper.toDto(RarityOverviewBuilder.builder()
                        .rarity(RarityBuilder.builder()
                                .id(5L)
                                .name("Legendary")
                                .color("#f0a020")
                                .effect(RarityEffect.SHINE)
                                .pullChance(500)
                                .maxCreationChance(1600)
                                .duplicateCoins(50)
                                .build())
                        .items(27)
                        .waitingCreations(4)
                        .build()))
                .isEqualTo(RarityDtoBuilder.builder()
                        .id(5)
                        .name("Legendary")
                        .color("#f0a020")
                        .effect(RarityEffect.SHINE)
                        .pullChance(500)
                        .maxCreationChance(1600)
                        .duplicateCoins(50)
                        .items(27)
                        .waitingCreations(4)
                        .build());
    }
}
