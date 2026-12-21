package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.domain.queue.ActivityOverviewBuilder;
import com.ass.dto.ActivityDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ActivityDtoMapperTest {

    @InjectMocks
    private ActivityDtoMapper activityDtoMapper;

    @Test
    void toDtoExposesOnlyWhatPlayersSeeIncludingTheNumberPlaying() {
        assertThat(activityDtoMapper.toDto(ActivityOverviewBuilder.builder()
                        .activity(ActivityBuilder.builder()
                                .id(4L)
                                .name("maimai")
                                .capacity(2)
                                .minimumCycleSeconds(60)
                                .enabled(true)
                                .build())
                        .playingCount(1)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(ActivityDtoBuilder.builder()
                        .id(4L)
                        .name("maimai")
                        .playing(1)
                        .capacity(2)
                        .build());
    }
}
