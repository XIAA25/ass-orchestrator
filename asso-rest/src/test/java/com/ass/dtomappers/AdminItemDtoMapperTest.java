package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.dto.AdminItemDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminItemDtoMapperTest {

    @InjectMocks
    private AdminItemDtoMapper adminItemDtoMapper;

    @Test
    void theImageBecomesAnAddressThatChangesWithIt() {
        assertThat(adminItemDtoMapper.toDto(GachaItemBuilder.builder()
                        .id(7L)
                        .name("Kirby")
                        .description("Eats everything")
                        .rarityId(3)
                        .imageId(12L)
                        .authorName("alice")
                        .build()))
                .isEqualTo(AdminItemDtoBuilder.builder()
                        .id(7)
                        .name("Kirby")
                        .description("Eats everything")
                        .rarityId(3)
                        .imageUrl("/api/admin/gacha/items/7/image?version=12")
                        .author("alice")
                        .build());
    }
}
