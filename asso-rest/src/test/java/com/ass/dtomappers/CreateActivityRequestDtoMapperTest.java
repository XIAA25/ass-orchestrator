package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.dto.CreateActivityRequestDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CreateActivityRequestDtoMapperTest {

    @InjectMocks
    private CreateActivityRequestDtoMapper createActivityRequestDtoMapper;

    @Test
    void toDomainCopiesTheGivenFieldsAndLeavesIdAndFlagToTheQueueFeature() {
        assertThat(createActivityRequestDtoMapper.toDomain(CreateActivityRequestDtoBuilder.builder()
                        .name("maimai")
                        .capacity(2)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(500)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(ActivityBuilder.builder()
                        .name("maimai")
                        .capacity(2)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(500)
                        .build());
    }
}
