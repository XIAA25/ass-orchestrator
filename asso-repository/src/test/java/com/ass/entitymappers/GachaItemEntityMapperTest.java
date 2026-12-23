package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.gacha.GachaItem;
import com.ass.domain.gacha.GachaItemBuilder;
import com.ass.entities.GachaItemEntity;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GachaItemEntityMapperTest {

    @InjectMocks
    private GachaItemEntityMapper gachaItemEntityMapper;

    @Test
    void itKeepsEveryFieldBothWays() {
        GachaItem gachaItem = GachaItemBuilder.builder()
                .id(7L)
                .name("Kirby")
                .description("Eats everything")
                .rarityId(3)
                .imageId(12L)
                .authorId(5L)
                .authorName("alice")
                .build();
        GachaItemEntity gachaItemEntity = new GachaItemEntity();
        gachaItemEntity.setId(7L);
        gachaItemEntity.setAuthorName("alice");

        gachaItemEntityMapper.copyToEntity(gachaItem, gachaItemEntity);

        assertThat(gachaItemEntityMapper.toDomain(gachaItemEntity)).isEqualTo(gachaItem);
    }
}
