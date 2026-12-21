package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.domain.queue.PlayerCycleTotalsBuilder;
import com.ass.domain.queue.SessionSummaryBuilder;
import com.ass.dto.ArcadeSessionDtoBuilder;
import com.ass.dto.PlayerCycleTotalsDtoBuilder;
import com.ass.dto.SessionSummaryDtoBuilder;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class SessionSummaryDtoMapperTest {

    private static final Instant STARTED = Instant.parse("2026-12-21T18:00:00Z");

    @Spy
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Spy
    private PlayerCycleTotalsDtoMapper playerCycleTotalsDtoMapper;

    @InjectMocks
    private SessionSummaryDtoMapper sessionSummaryDtoMapper;

    @Test
    void toDtoMapsTheSessionAndEveryTotalInOrder() {
        assertThat(sessionSummaryDtoMapper.toDto(SessionSummaryBuilder.builder()
                        .session(ArcadeSessionBuilder.builder()
                                .id(3L)
                                .startedAt(STARTED)
                                .build())
                        .totals(List.of(
                                PlayerCycleTotalsBuilder.builder()
                                        .userId(5L)
                                        .username("alice")
                                        .cycles(2)
                                        .build(),
                                PlayerCycleTotalsBuilder.builder()
                                        .userId(6L)
                                        .username("bob")
                                        .cycles(1)
                                        .build()))
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(SessionSummaryDtoBuilder.builder()
                        .session(ArcadeSessionDtoBuilder.builder()
                                .id(3L)
                                .startedAt(STARTED)
                                .running(true)
                                .build())
                        .totals(List.of(
                                PlayerCycleTotalsDtoBuilder.builder()
                                        .userId(5L)
                                        .username("alice")
                                        .cycles(2)
                                        .build(),
                                PlayerCycleTotalsDtoBuilder.builder()
                                        .userId(6L)
                                        .username("bob")
                                        .cycles(1)
                                        .build()))
                        .build());
    }
}
