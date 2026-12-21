package com.ass.dtomappers;

import com.ass.domain.queue.ActivityQueue;
import com.ass.dto.ActivityQueueDto;
import com.ass.dto.ActivityQueueDtoBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class ActivityQueueDtoMapper {

    @Autowired
    private QueuePlayerDtoMapper queuePlayerDtoMapper;

    public ActivityQueueDto toDto(ActivityQueue activityQueue) {
        return ActivityQueueDtoBuilder.builder()
                .activityId(activityQueue.activityId())
                .now(activityQueue.now())
                .pausedSince(activityQueue.pausedSince())
                .playing(activityQueue.playing().stream()
                        .map(queuePlayerDtoMapper::toDto)
                        .toList())
                .offered(activityQueue.offered().stream()
                        .map(queuePlayerDtoMapper::toDto)
                        .toList())
                .waiting(activityQueue.waiting().stream()
                        .map(queuePlayerDtoMapper::toDto)
                        .toList())
                .build();
    }
}
