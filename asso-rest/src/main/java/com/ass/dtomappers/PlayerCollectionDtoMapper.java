package com.ass.dtomappers;

import com.ass.domain.gacha.CollectionRarity;
import com.ass.domain.gacha.PlayerCollection;
import com.ass.domain.gacha.Rarity;
import com.ass.dto.CollectionRarityDto;
import com.ass.dto.CollectionRarityDtoBuilder;
import com.ass.dto.PlayerCollectionDto;
import com.ass.dto.PlayerCollectionDtoBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PlayerCollectionDtoMapper {

    @Autowired
    private OwnedItemDtoMapper ownedItemDtoMapper;

    public PlayerCollectionDto toDto(PlayerCollection playerCollection) {
        return PlayerCollectionDtoBuilder.builder()
                .userId(playerCollection.userId())
                .username(playerCollection.username())
                .rarities(playerCollection.rarities().stream()
                        .map(PlayerCollectionDtoMapper::toDto)
                        .toList())
                .items(playerCollection.items().stream()
                        .map(ownedItemDtoMapper::toDto)
                        .toList())
                .build();
    }

    private static CollectionRarityDto toDto(CollectionRarity collectionRarity) {
        Rarity rarity = collectionRarity.rarity();
        return CollectionRarityDtoBuilder.builder()
                .id(rarity.id())
                .name(rarity.name())
                .color(rarity.color())
                .effect(rarity.effect())
                .items(collectionRarity.items())
                .owned(collectionRarity.owned())
                .build();
    }
}
