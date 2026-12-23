package com.ass.dtomappers;

import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityOverview;
import com.ass.dto.RarityDto;
import com.ass.dto.RarityDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class RarityDtoMapper {

    public RarityDto toDto(RarityOverview rarityOverview) {
        Rarity rarity = rarityOverview.rarity();
        return RarityDtoBuilder.builder()
                .id(rarity.id())
                .name(rarity.name())
                .color(rarity.color())
                .effect(rarity.effect())
                .pullChance(rarity.pullChance())
                .maxCreationChance(rarity.maxCreationChance())
                .duplicateCoins(rarity.duplicateCoins())
                .items(rarityOverview.items())
                .waitingCreations(rarityOverview.waitingCreations())
                .build();
    }
}
