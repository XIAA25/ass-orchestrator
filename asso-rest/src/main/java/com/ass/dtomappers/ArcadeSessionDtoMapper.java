package com.ass.dtomappers;

import com.ass.domain.queue.ArcadeSession;
import com.ass.dto.ArcadeSessionDto;
import com.ass.dto.ArcadeSessionDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class ArcadeSessionDtoMapper {

    public ArcadeSessionDto toDto(ArcadeSession arcadeSession) {
        return ArcadeSessionDtoBuilder.builder()
                .id(arcadeSession.id())
                .startedAt(arcadeSession.startedAt())
                .endedAt(arcadeSession.endedAt())
                .running(arcadeSession.endedAt() == null)
                .build();
    }
}
