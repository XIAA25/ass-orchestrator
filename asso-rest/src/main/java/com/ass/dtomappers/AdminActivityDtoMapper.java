package com.ass.dtomappers;

import com.ass.domain.queue.Activity;
import com.ass.dto.AdminActivityDto;
import com.ass.dto.AdminActivityDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class AdminActivityDtoMapper {

    public AdminActivityDto toDto(Activity activity) {
        return AdminActivityDtoBuilder.builder()
                .id(activity.id())
                .name(activity.name())
                .capacity(activity.capacity())
                .minimumCycleSeconds(activity.minimumCycleSeconds())
                .coinsPerCycle(activity.coinsPerCycle())
                .enabled(activity.enabled())
                .build();
    }
}
