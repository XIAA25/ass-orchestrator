package com.ass.dtomappers;

import com.ass.domain.queue.ActivityOverview;
import com.ass.dto.ActivityDto;
import com.ass.dto.ActivityDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class ActivityDtoMapper {

    public ActivityDto toDto(ActivityOverview activityOverview) {
        return ActivityDtoBuilder.builder()
                .id(activityOverview.activity().id())
                .name(activityOverview.activity().name())
                .playing(activityOverview.playingCount())
                .capacity(activityOverview.activity().capacity())
                .build();
    }
}
