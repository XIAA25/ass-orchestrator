package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ArcadeSession;
import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.entities.ArcadeSessionEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ArcadeSessionEntityMapperTest {

    private static final Instant STARTED = Instant.parse("2026-12-21T18:00:00Z");
    private static final Instant ENDED = Instant.parse("2026-12-21T23:30:00Z");
    private static final ArcadeSession SESSION = ArcadeSessionBuilder.builder()
            .id(3L)
            .startedAt(STARTED)
            .endedAt(ENDED)
            .build();

    @InjectMocks
    private ArcadeSessionEntityMapper arcadeSessionEntityMapper;

    @Test
    void toDomainCopiesEveryField() {
        ArcadeSessionEntity entity =
                ArcadeSessionEntity.builder().startedAt(STARTED).endedAt(ENDED).build();
        entity.setId(3L);

        assertThat(arcadeSessionEntityMapper.toDomain(entity))
                .usingRecursiveComparison()
                .isEqualTo(SESSION);
    }

    @Test
    void toEntityAndCopyToEntityCopyEveryFieldExceptTheId() {
        ArcadeSessionEntity expected =
                ArcadeSessionEntity.builder().startedAt(STARTED).endedAt(ENDED).build();
        assertThat(arcadeSessionEntityMapper.toEntity(SESSION))
                .usingRecursiveComparison()
                .isEqualTo(expected);

        Instant created = Instant.parse("2026-12-21T18:00:01Z");
        ArcadeSessionEntity loaded =
                ArcadeSessionEntity.builder().startedAt(STARTED).build();
        loaded.setId(3L);
        loaded.setCreated(created);
        arcadeSessionEntityMapper.copyToEntity(SESSION, loaded);
        assertThat(loaded.getCreated()).isEqualTo(created);
        assertThat(arcadeSessionEntityMapper.toDomain(loaded))
                .usingRecursiveComparison()
                .isEqualTo(SESSION);
    }
}
