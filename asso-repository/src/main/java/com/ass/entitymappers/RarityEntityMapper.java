package com.ass.entitymappers;

import com.ass.domain.gacha.Rarity;
import com.ass.domain.gacha.RarityBuilder;
import com.ass.entities.RarityEntity;
import org.springframework.stereotype.Component;

@Component
public class RarityEntityMapper {

    public Rarity toDomain(RarityEntity rarityEntity) {
        return RarityBuilder.builder()
                .id(rarityEntity.getId())
                .name(rarityEntity.getName())
                .color(rarityEntity.getColor())
                .effect(rarityEntity.getEffect())
                .pullChance(rarityEntity.getPullChance())
                .maxCreationChance(rarityEntity.getMaxCreationChance())
                .duplicateCoins(rarityEntity.getDuplicateCoins())
                .build();
    }

    /** Onto a new or a loaded row, which keeps its id and timestamps. The position is the rarity's place in the list. */
    public void copyToEntity(Rarity rarity, int position, RarityEntity rarityEntity) {
        rarityEntity.setPosition(position);
        rarityEntity.setName(rarity.name());
        rarityEntity.setColor(rarity.color());
        rarityEntity.setEffect(rarity.effect());
        rarityEntity.setPullChance(rarity.pullChance());
        rarityEntity.setMaxCreationChance(rarity.maxCreationChance());
        rarityEntity.setDuplicateCoins(rarity.duplicateCoins());
    }
}
