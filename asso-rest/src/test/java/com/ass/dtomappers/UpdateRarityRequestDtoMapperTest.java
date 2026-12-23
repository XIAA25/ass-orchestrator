package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.RarityBuilder;
import com.ass.domain.gacha.RarityEffect;
import com.ass.dto.UpdateRarityRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateRarityRequestDtoMapperTest {

    @InjectMocks
    private UpdateRarityRequestDtoMapper updateRarityRequestDtoMapper;

    @Test
    void itKeepsEveryField() {
        assertThat(updateRarityRequestDtoMapper.toDomain(UpdateRarityRequestDtoBuilder.builder()
                        .id(5L)
                        .name("Legendary")
                        .color("#f0a020")
                        .effect(RarityEffect.SHINE)
                        .pullChance(500)
                        .maxCreationChance(1600)
                        .duplicateCoins(50)
                        .build()))
                .isEqualTo(RarityBuilder.builder()
                        .id(5L)
                        .name("Legendary")
                        .color("#f0a020")
                        .effect(RarityEffect.SHINE)
                        .pullChance(500)
                        .maxCreationChance(1600)
                        .duplicateCoins(50)
                        .build());
    }
}
