package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.QueueStatusBuilder;
import com.ass.dto.QueueStatusDtoBuilder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueueStatusDtoMapperTest {

    @InjectMocks
    private QueueStatusDtoMapper queueStatusDtoMapper;

    @Test
    void pausedWhenThereIsAPauseTime() {
        Instant pausedSince = Instant.parse("2026-12-21T20:00:00Z");

        assertThat(queueStatusDtoMapper.toDto(
                        QueueStatusBuilder.builder().pausedSince(pausedSince).build()))
                .usingRecursiveComparison()
                .isEqualTo(QueueStatusDtoBuilder.builder()
                        .paused(true)
                        .pausedSince(pausedSince)
                        .build());
    }

    @Test
    void runningWithoutAPauseTime() {
        assertThat(queueStatusDtoMapper.toDto(QueueStatusBuilder.builder().build()))
                .usingRecursiveComparison()
                .isEqualTo(QueueStatusDtoBuilder.builder().paused(false).build());
    }
}
