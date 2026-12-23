package com.ass.dtomappers;

import com.ass.domain.gacha.GachaItem;
import com.ass.dto.AdminItemDto;
import com.ass.dto.AdminItemDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class AdminItemDtoMapper {

    public AdminItemDto toDto(GachaItem gachaItem) {
        return AdminItemDtoBuilder.builder()
                .id(gachaItem.id())
                .name(gachaItem.name())
                .description(gachaItem.description())
                .rarityId(gachaItem.rarityId())
                .imageUrl(String.format(
                        "/api/admin/gacha/items/%d/image?version=%d", gachaItem.id(), gachaItem.imageId()))
                .author(gachaItem.authorName())
                .build();
    }
}
