package com.ass.dtomappers;

import com.ass.domain.gacha.Gift;
import com.ass.dto.GiftDto;
import com.ass.dto.GiftDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class GiftDtoMapper {

    public GiftDto toDto(Gift gift) {
        return GiftDtoBuilder.builder()
                .id(gift.id())
                .kind(gift.kind())
                .amount(gift.amount())
                .rarityName(gift.rarityName())
                .build();
    }
}
