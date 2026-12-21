package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.QueuePlayerBuilder;
import com.ass.dto.QueuePlayerDtoBuilder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class QueuePlayerDtoMapperTest {

    @InjectMocks
    private QueuePlayerDtoMapper queuePlayerDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        Instant started = Instant.parse("2026-12-21T20:00:00Z");

        assertThat(queuePlayerDtoMapper.toDto(QueuePlayerBuilder.builder()
                        .userId(100L)
                        .username("player1")
                        .skipCount(1)
                        .playStartedAt(started)
                        .cycles(4)
                        .forgivenCycles(2)
                        .catchUps(3)
                        .prioritized(true)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(QueuePlayerDtoBuilder.builder()
                        .userId(100L)
                        .username("player1")
                        .skipCount(1)
                        .playStartedAt(started)
                        .cycles(4)
                        .forgivenCycles(2)
                        .catchUps(3)
                        .prioritized(true)
                        .build());
    }
}
