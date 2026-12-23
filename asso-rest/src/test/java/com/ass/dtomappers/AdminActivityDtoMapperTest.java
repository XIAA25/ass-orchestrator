package com.ass.dtomappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.queue.ActivityBuilder;
import com.ass.dto.AdminActivityDtoBuilder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AdminActivityDtoMapperTest {

    @InjectMocks
    private AdminActivityDtoMapper adminActivityDtoMapper;

    @Test
    void toDtoCopiesEveryField() {
        assertThat(adminActivityDtoMapper.toDto(ActivityBuilder.builder()
                        .id(4L)
                        .name("maimai")
                        .capacity(2)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(500)
                        .enabled(false)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(AdminActivityDtoBuilder.builder()
                        .id(4L)
                        .name("maimai")
                        .capacity(2)
                        .minimumCycleSeconds(60)
                        .coinsPerCycle(500)
                        .enabled(false)
                        .build());
    }
}
