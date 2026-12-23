package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GiftBuilder;
import com.ass.domain.gacha.GiftKind;
import com.ass.dto.GiftDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GiftDtoMapperTest {

    @InjectMocks
    private GiftDtoMapper giftDtoMapper;

    @Test
    void itSaysWhatWasGiven() {
        assertThat(giftDtoMapper.toDto(GiftBuilder.builder()
                        .id(7L)
                        .userId(4)
                        .kind(GiftKind.CREATIONS)
                        .amount(5)
                        .rarityId(3L)
                        .rarityName("Rare")
                        .build()))
                .isEqualTo(GiftDtoBuilder.builder()
                        .id(7)
                        .kind(GiftKind.CREATIONS)
                        .amount(5)
                        .rarityName("Rare")
                        .build());
    }
}
