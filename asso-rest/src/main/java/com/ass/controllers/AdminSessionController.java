package com.ass.controllers;

import com.ass.dto.ArcadeSessionDto;
import com.ass.dtomappers.ArcadeSessionDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/sessions")
@Tag(name = "Sessions (admin)", description = "Start and end the evening; queues only work during a session")
public class AdminSessionController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private ArcadeSessionDtoMapper arcadeSessionDtoMapper;

    @PostMapping("/start")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Start a session: the queues open. Refused while a session runs")
    public ArcadeSessionDto startSession() {
        return arcadeSessionDtoMapper.toDto(queueFacade.startSession());
    }

    @PostMapping("/end")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "End the session: everyone is kicked out, queues, cooldowns and the pause are reset")
    public ArcadeSessionDto endSession() {
        return arcadeSessionDtoMapper.toDto(queueFacade.endSession());
    }
}
