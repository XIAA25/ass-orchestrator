package com.ass.dtomappers;

import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityBuilder;
import com.ass.dto.UpdateRarityRequestDto;
import org.springframework.stereotype.Component;

// Request-only DTO: maps inbound only. Its fields are required (@NotNull), so unboxing is safe.
@Component
public class UpdateRarityRequestDtoMapper {

    public Rarity toDomain(UpdateRarityRequestDto updateRarityRequestDto) {
        return RarityBuilder.builder()
                .id(updateRarityRequestDto.id())
                .name(updateRarityRequestDto.name())
                .color(updateRarityRequestDto.color())
                .effect(updateRarityRequestDto.effect())
                .pullChance(updateRarityRequestDto.pullChance())
                .maxCreationChance(updateRarityRequestDto.maxCreationChance())
                .duplicateCoins(updateRarityRequestDto.duplicateCoins())
                .build();
    }
}
