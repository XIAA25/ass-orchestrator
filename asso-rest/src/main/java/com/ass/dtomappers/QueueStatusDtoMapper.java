package com.ass.dtomappers;

import com.ass.domain.queue.QueueStatus;
import com.ass.dto.QueueStatusDto;
import com.ass.dto.QueueStatusDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class QueueStatusDtoMapper {

    public QueueStatusDto toDto(QueueStatus queueStatus) {
        return QueueStatusDtoBuilder.builder()
                .paused(queueStatus.pausedSince() != null)
                .pausedSince(queueStatus.pausedSince())
                .build();
    }
}
