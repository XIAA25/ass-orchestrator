package com.ass.dtomappers;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.Pull;
import com.ass.domain.gacha.PullOutcome;
import com.ass.dto.PullDto;
import com.ass.dto.PullDtoBuilder;
import com.ass.dto.PullOutcomeDto;
import com.ass.dto.PullOutcomeDtoBuilder;
import com.ass.dto.PulledItemDto;
import com.ass.dto.PulledItemDtoBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PullOutcomeDtoMapper {

    @Autowired
    private PlayerGachaDtoMapper playerGachaDtoMapper;

    public PullOutcomeDto toDto(PullOutcome pullOutcome) {
        return PullOutcomeDtoBuilder.builder()
                .pulls(pullOutcome.pulls().stream().map(this::toDto).toList())
                .gacha(playerGachaDtoMapper.toDto(pullOutcome.playerGacha()))
                .build();
    }

    private PullDto toDto(Pull pull) {
        return PullDtoBuilder.builder()
                .kind(pull.kind())
                .rarityId(pull.rarityId())
                .item(pull.item() == null ? null : toDto(pull.item()))
                .coins(pull.coins())
                .build();
    }

    private PulledItemDto toDto(GachaItem item) {
        return PulledItemDtoBuilder.builder()
                .id(item.id())
                .name(item.name())
                .description(item.description())
                .imageUrl(OwnedItemDtoMapper.imageUrlOf(item))
                .author(item.authorName())
                .build();
    }
}
