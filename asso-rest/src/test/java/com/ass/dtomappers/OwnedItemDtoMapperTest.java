package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.domain.gacha.OwnedItemBuilder;
import com.ass.dto.OwnedItemDtoBuilder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OwnedItemDtoMapperTest {

    private static final Instant UNLOCKED_AT = Instant.parse("2026-12-23T20:00:00Z");

    @InjectMocks
    private OwnedItemDtoMapper ownedItemDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(ownedItemDtoMapper.toDto(OwnedItemBuilder.builder()
                        .item(GachaItemBuilder.builder()
                                .id(7L)
                                .name("Kirby")
                                .description("Pink")
                                .rarityId(3)
                                .imageId(12L)
                                .authorName("alice")
                                .build())
                        .unlockedAt(UNLOCKED_AT)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(OwnedItemDtoBuilder.builder()
                        .id(7)
                        .name("Kirby")
                        .description("Pink")
                        .rarityId(3)
                        .imageUrl("/api/gacha/items/7/image?version=12")
                        .author("alice")
                        .unlockedAt(UNLOCKED_AT)
                        .build());
    }
}
