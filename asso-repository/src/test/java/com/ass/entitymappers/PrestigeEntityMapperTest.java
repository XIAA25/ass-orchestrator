package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.achievement.Prestige;
import com.ass.domain.achievement.PrestigeBuilder;
import com.ass.entities.PrestigeEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PrestigeEntityMapperTest {

    private static final Instant PRESTIGED_AT = Instant.parse("2026-12-22T20:00:00Z");
    private static final Prestige PRESTIGE = PrestigeBuilder.builder()
            .userId(5)
            .reward(500)
            .prestigedAt(PRESTIGED_AT)
            .build();
    private static final PrestigeEntity ENTITY = PrestigeEntity.builder()
            .userId(5)
            .reward(500)
            .prestigedAt(PRESTIGED_AT)
            .build();

    @InjectMocks
    private PrestigeEntityMapper prestigeEntityMapper;

    @Test
    void toEntityCopiesEveryField() {
        assertThat(prestigeEntityMapper.toEntity(PRESTIGE))
                .usingRecursiveComparison()
                .isEqualTo(ENTITY);
    }

    @Test
    void toDomainCopiesEveryField() {
        assertThat(prestigeEntityMapper.toDomain(ENTITY))
                .usingRecursiveComparison()
                .isEqualTo(PRESTIGE);
    }
}
