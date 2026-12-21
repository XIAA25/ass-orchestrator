package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityQueueBuilder;
import com.ass.domain.queue.QueuePlayer;
import com.ass.domain.queue.QueuePlayerBuilder;
import com.ass.dto.ActivityQueueDtoBuilder;
import com.ass.dto.QueuePlayerDtoBuilder;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityQueueDtoMapperTest {

    private static final Instant NOW = Instant.parse("2026-12-21T20:00:00Z");

    @Spy
    private QueuePlayerDtoMapper queuePlayerDtoMapper;

    @InjectMocks
    private ActivityQueueDtoMapper activityQueueDtoMapper;

    @Test
    void toDtoCopiesTheTimesAndEveryListInOrder() {
        assertThat(activityQueueDtoMapper.toDto(ActivityQueueBuilder.builder()
                        .activityId(1L)
                        .now(NOW)
                        .pausedSince(NOW.minusSeconds(60))
                        .playing(List.of(player(100L, "a")))
                        .offered(List.of(player(101L, "b")))
                        .waiting(List.of(player(102L, "c"), player(103L, "d")))
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(ActivityQueueDtoBuilder.builder()
                        .activityId(1L)
                        .now(NOW)
                        .pausedSince(NOW.minusSeconds(60))
                        .playing(List.of(QueuePlayerDtoBuilder.builder()
                                .userId(100L)
                                .username("a")
                                .build()))
                        .offered(List.of(QueuePlayerDtoBuilder.builder()
                                .userId(101L)
                                .username("b")
                                .build()))
                        .waiting(List.of(
                                QueuePlayerDtoBuilder.builder()
                                        .userId(102L)
                                        .username("c")
                                        .build(),
                                QueuePlayerDtoBuilder.builder()
                                        .userId(103L)
                                        .username("d")
                                        .build()))
                        .build());
    }

    private static QueuePlayer player(long userId, String username) {
        return QueuePlayerBuilder.builder().userId(userId).username(username).build();
    }
}
