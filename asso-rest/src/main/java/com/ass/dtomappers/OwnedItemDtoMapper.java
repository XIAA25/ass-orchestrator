package com.ass.dtomappers;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.OwnedItem;
import com.ass.dto.OwnedItemDto;
import com.ass.dto.OwnedItemDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class OwnedItemDtoMapper {

    public OwnedItemDto toDto(OwnedItem ownedItem) {
        GachaItem item = ownedItem.item();
        return OwnedItemDtoBuilder.builder()
                .id(item.id())
                .name(item.name())
                .description(item.description())
                .rarityId(item.rarityId())
                .imageUrl(imageUrlOf(item))
                .author(item.authorName())
                .unlockedAt(ownedItem.unlockedAt())
                .build();
    }

    /** Changes with every new image, so browsers can keep each one. */
    static String imageUrlOf(GachaItem item) {
        return String.format("/api/gacha/items/%d/image?version=%d", item.id(), item.imageId());
    }
}
