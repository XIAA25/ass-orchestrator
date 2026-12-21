package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.dto.ArcadeSessionDtoBuilder;
import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ArcadeSessionDtoMapperTest {

    private static final Instant STARTED = Instant.parse("2026-12-21T18:00:00Z");

    @InjectMocks
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Test
    void aSessionWithoutEndIsRunning() {
        assertThat(arcadeSessionDtoMapper.toDto(
                        ArcadeSessionBuilder.builder().id(3L).startedAt(STARTED).build()))
                .usingRecursiveComparison()
                .isEqualTo(ArcadeSessionDtoBuilder.builder()
                        .id(3L)
                        .startedAt(STARTED)
                        .running(true)
                        .build());
    }

    @Test
    void anEndedSessionIsNotRunning() {
        Instant ended = STARTED.plusSeconds(3600);

        assertThat(arcadeSessionDtoMapper.toDto(ArcadeSessionBuilder.builder()
                        .id(3L)
                        .startedAt(STARTED)
                        .endedAt(ended)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(ArcadeSessionDtoBuilder.builder()
                        .id(3L)
                        .startedAt(STARTED)
                        .endedAt(ended)
                        .running(false)
                        .build());
    }
}
