package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ArcadeSessionBuilder;
import com.ass.domain.queue.BoardActivityBuilder;
import com.ass.domain.queue.BoardBuilder;
import com.ass.domain.queue.QueuePlayer;
import com.ass.domain.queue.QueuePlayerBuilder;
import com.ass.domain.queue.QueueSettings;
import com.ass.dto.ArcadeSessionDtoBuilder;
import com.ass.dto.BoardActivityDtoBuilder;
import com.ass.dto.BoardDtoBuilder;
import com.ass.dto.QueuePlayerDto;
import com.ass.dto.QueuePlayerDtoBuilder;
import com.ass.dto.QueueSettingsDto;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class BoardDtoMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-21T20:00:00Z");

    @Spy
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Spy
    private QueuePlayerDtoMapper queuePlayerDtoMapper;

    @Spy
    private QueueSettingsDtoMapper queueSettingsDtoMapper;

    @InjectMocks
    private BoardDtoMapper boardDtoMapper;

    @Test
    void toDtoCopiesTheTimesTheSessionAndEveryActivityWithItsLists() {
        assertThat(boardDtoMapper.toDto(BoardBuilder.builder()
                        .now(NOW)
                        .pausedSince(NOW.minusSeconds(30))
                        .session(ArcadeSessionBuilder.builder()
                                .id(3L)
                                .startedAt(NOW.minusSeconds(3600))
                                .build())
                        .activities(List.of(BoardActivityBuilder.builder()
                                .id(1L)
                                .name("maimai")
                                .capacity(2)
                                .coinsPerCycle(500)
                                .playing(List.of(player(100L, "ann")))
                                .offered(List.of(player(101L, "bob")))
                                .waiting(List.of(player(102L, "cid"), player(103L, "dan")))
                                .build()))
                        .queueSettings(new QueueSettings(120, 30, 10, 1, 100))
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(BoardDtoBuilder.builder()
                        .now(NOW)
                        .pausedSince(NOW.minusSeconds(30))
                        .session(ArcadeSessionDtoBuilder.builder()
                                .id(3L)
                                .startedAt(NOW.minusSeconds(3600))
                                .running(true)
                                .build())
                        .activities(List.of(BoardActivityDtoBuilder.builder()
                                .id(1L)
                                .name("maimai")
                                .capacity(2)
                                .coinsPerCycle(500)
                                .playing(List.of(playerDto(100L, "ann")))
                                .offered(List.of(playerDto(101L, "bob")))
                                .waiting(List.of(playerDto(102L, "cid"), playerDto(103L, "dan")))
                                .build()))
                        .queueSettings(new QueueSettingsDto(120, 30, 10, 1, 100))
                        .build());
    }

    @Test
    void withoutARunningSessionTheSessionIsNull() {
        assertThat(boardDtoMapper
                        .toDto(BoardBuilder.builder()
                                .now(NOW)
                                .activities(List.of())
                                .queueSettings(new QueueSettings(120, 30, 10, 1, 100))
                                .build())
                        .session())
                .isNull();
    }

    private static QueuePlayer player(long userId, String username) {
        return QueuePlayerBuilder.builder().userId(userId).username(username).build();
    }

    private static QueuePlayerDto playerDto(long userId, String username) {
        return QueuePlayerDtoBuilder.builder().userId(userId).username(username).build();
    }
}
