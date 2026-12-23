package com.ass.dtomappers;

import com.ass.domain.queue.Activity;
import com.ass.domain.queue.ActivityBuilder;
import com.ass.dto.CreateActivityRequestDto;
import org.springframework.stereotype.Component;

// Request-only DTO: maps inbound only. The id and on/off flag are decided by the queue feature.
@Component
public class CreateActivityRequestDtoMapper {

    public Activity toDomain(CreateActivityRequestDto createActivityRequestDto) {
        return ActivityBuilder.builder()
                .name(createActivityRequestDto.name())
                .capacity(createActivityRequestDto.capacity())
                .minimumCycleSeconds(createActivityRequestDto.minimumCycleSeconds())
                .coinsPerCycle(createActivityRequestDto.coinsPerCycle())
                .build();
    }
}
