package com.ass.controllers;

import com.ass.dto.ArcadeSessionDto;
import com.ass.dto.SessionSummaryDto;
import com.ass.dtomappers.ArcadeSessionDtoMapper;
import com.ass.dtomappers.SessionSummaryDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sessions")
@Tag(name = "Sessions", description = "Session history: each player's cycles and play time per activity")
public class SessionController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @Autowired
    private SessionSummaryDtoMapper sessionSummaryDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Every session, newest first")
    public List<ArcadeSessionDto> listSessions() {
        return queueFacade.listSessions().stream()
                .map(arcadeSessionDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/current")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The running session's totals so far (404 when none runs)")
    public SessionSummaryDto getCurrentSession() {
        return sessionSummaryDtoMapper.toDto(queueFacade.getCurrentSessionSummary());
    }

    @GetMapping("/{sessionId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "A session's totals per player and activity")
    public SessionSummaryDto getSession(@PathVariable long sessionId) {
        return sessionSummaryDtoMapper.toDto(queueFacade.getSessionSummary(sessionId));
    }
}
