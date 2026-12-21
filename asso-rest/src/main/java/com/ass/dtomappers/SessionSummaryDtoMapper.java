package com.ass.dtomappers;

import com.ass.domain.queue.SessionSummary;
import com.ass.dto.SessionSummaryDto;
import com.ass.dto.SessionSummaryDtoBuilder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class SessionSummaryDtoMapper {

    @Autowired
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Autowired
    private PlayerCycleTotalsDtoMapper playerCycleTotalsDtoMapper;

    public SessionSummaryDto toDto(SessionSummary sessionSummary) {
        return SessionSummaryDtoBuilder.builder()
                .session(arcadeSessionDtoMapper.toDto(sessionSummary.session()))
                .totals(sessionSummary.totals().stream()
                        .map(playerCycleTotalsDtoMapper::toDto)
                        .toList())
                .build();
    }
}
