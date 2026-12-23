package com.ass.dtomappers;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.dto.UpdateActivityRequestDto;
import org.springframework.stereotype.Component;

// Request-only DTO: maps inbound only. The id comes from the URL.
@Component
public class UpdateActivityRequestDtoMapper {

    public Activity toDomain(long id, UpdateActivityRequestDto updateActivityRequestDto) {
        return ActivityBuilder.builder()
                .id(id)
                .name(updateActivityRequestDto.name())
                .capacity(updateActivityRequestDto.capacity())
                .minimumCycleSeconds(updateActivityRequestDto.minimumCycleSeconds())
                .coinsPerCycle(updateActivityRequestDto.coinsPerCycle())
                .enabled(updateActivityRequestDto.enabled())
                .build();
    }
}
