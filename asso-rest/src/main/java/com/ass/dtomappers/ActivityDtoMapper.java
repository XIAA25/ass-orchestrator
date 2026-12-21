package com.ass.dtomappers;

import com.ass.domain.queue.Activity;
import com.ass.dto.ActivityDto;
import com.ass.dto.ActivityDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class ActivityDtoMapper {

    public ActivityDto toDto(Activity activity) {
        return ActivityDtoBuilder.builder()
                .id(activity.id())
                .name(activity.name())
                .capacity(activity.capacity())
                .build();
    }
}
