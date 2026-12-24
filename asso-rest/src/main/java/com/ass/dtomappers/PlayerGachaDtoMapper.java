package com.ass.dtomappers;

import com.ass.domain.gacha.PlayerGacha;
import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityProgress;
import com.ass.dto.PlayerGachaDto;
import com.ass.dto.PlayerGachaDtoBuilder;
import com.ass.dto.RarityProgressDto;
import com.ass.dto.RarityProgressDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PlayerGachaDtoMapper {

    public PlayerGachaDto toDto(PlayerGacha playerGacha) {
        return PlayerGachaDtoBuilder.builder()
                .balance(playerGacha.balance())
                .freePulls(playerGacha.freePulls())
                .bonusPercent(playerGacha.bonusPercent())
                .nextBonusPercent(playerGacha.nextBonusPercent())
                .pullPrice(playerGacha.gachaSettings().pullPrice())
                .maxWaitingCreations(playerGacha.gachaSettings().maxWaitingCreations())
                .rarities(playerGacha.rarities().stream().map(this::toDto).toList())
                .build();
    }

    private RarityProgressDto toDto(RarityProgress rarityProgress) {
        Rarity rarity = rarityProgress.rarity();
        return RarityProgressDtoBuilder.builder()
                .id(rarity.id())
                .name(rarity.name())
                .color(rarity.color())
                .effect(rarity.effect())
                .pullChance(rarity.pullChance())
                .items(rarityProgress.items())
                .owned(rarityProgress.owned())
                .waitingCreations(rarityProgress.waitingCreations())
                .build();
    }
}
