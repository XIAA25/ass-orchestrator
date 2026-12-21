package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.PlayerCycleTotalsBuilder;
import com.ass.dto.PlayerCycleTotalsDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class PlayerCycleTotalsDtoMapperTest {

    @InjectMocks
    private PlayerCycleTotalsDtoMapper playerCycleTotalsDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(playerCycleTotalsDtoMapper.toDto(PlayerCycleTotalsBuilder.builder()
                        .userId(5L)
                        .username("alice")
                        .activityId(1L)
                        .activityName("maimai")
                        .cycles(3)
                        .playedSeconds(540)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(PlayerCycleTotalsDtoBuilder.builder()
                        .userId(5L)
                        .username("alice")
                        .activityId(1L)
                        .activityName("maimai")
                        .cycles(3)
                        .playedSeconds(540)
                        .build());
    }
}
