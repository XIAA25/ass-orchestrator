package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.dto.UpdateActivityRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class UpdateActivityRequestDtoMapperTest {

    @InjectMocks
    private UpdateActivityRequestDtoMapper updateActivityRequestDtoMapper;

    @Test
    void toDomainCopiesEveryFieldAndTheIdFromTheUrl() {
        assertThat(updateActivityRequestDtoMapper.toDomain(
                        4L,
                        UpdateActivityRequestDtoBuilder.builder()
                                .name("maimai")
                                .capacity(2)
                                .minimumCycleSeconds(60)
                                .coinsPerCycle(500)
                                .enabled(false)
                                .build()))
                .usingRecursiveComparison()
                .isEqualTo(ActivityBuilder.builder()
                        .id(4L)
                        .name("maimai")
                        .capacity(2)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(500)
                        .enabled(false)
                        .build());
    }
}
