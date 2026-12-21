package com.ass.controllers;

import com.ass.dto.QueueStatusDto;
import com.ass.dtomappers.QueueStatusDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/queue/status")
@Tag(name = "Queue")
public class QueueStatusController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueStatusDtoMapper queueStatusDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Whether the queues are paused, and since when")
    public QueueStatusDto getStatus() {
        return queueStatusDtoMapper.toDto(queueFacade.getStatus());
    }
}
