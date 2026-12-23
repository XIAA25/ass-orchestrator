package com.ass.entitymappers;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.entities.GachaItemEntity;
import org.springframework.stereotype.Component;

@Component
public class GachaItemEntityMapper {

    public GachaItem toDomain(GachaItemEntity gachaItemEntity) {
        return GachaItemBuilder.builder()
                .id(gachaItemEntity.getId())
                .name(gachaItemEntity.getName())
                .description(gachaItemEntity.getDescription())
                .rarityId(gachaItemEntity.getRarityId())
                .imageId(gachaItemEntity.getImageId())
                .authorId(gachaItemEntity.getAuthorId())
                .authorName(gachaItemEntity.getAuthorName())
                .build();
    }

    /** Onto a new or a loaded row, which keeps its id and timestamps. */
    public void copyToEntity(GachaItem gachaItem, GachaItemEntity gachaItemEntity) {
        gachaItemEntity.setName(gachaItem.name());
        gachaItemEntity.setDescription(gachaItem.description());
        gachaItemEntity.setRarityId(gachaItem.rarityId());
        gachaItemEntity.setImageId(gachaItem.imageId());
        gachaItemEntity.setAuthorId(gachaItem.authorId());
    }
}
