package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.PlayBuilder;
import com.ass.domain.queue.PlayEndReason;
import com.ass.entities.PlayEntity;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlayEntityMapperTest {

    @InjectMocks
    private PlayEntityMapper playEntityMapper;

    @Test
    void toEntityCopiesEveryField() {
        Instant started = Instant.parse("2026-12-21T20:00:00Z");
        Instant ended = Instant.parse("2026-12-21T20:05:00Z");

        assertThat(playEntityMapper.toEntity(PlayBuilder.builder()
                        .sessionId(9L)
                        .activityId(1L)
                        .userId(100L)
                        .startedAt(started)
                        .endedAt(ended)
                        .playedSeconds(300)
                        .counted(true)
                        .endReason(PlayEndReason.DONE)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(PlayEntity.builder()
                        .sessionId(9L)
                        .activityId(1L)
                        .userId(100L)
                        .startedAt(started)
                        .endedAt(ended)
                        .playedSeconds(300)
                        .counted(true)
                        .endReason(PlayEndReason.DONE)
                        .build());
    }
}
