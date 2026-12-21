package com.ass.controllers;

import com.ass.dto.ActivityDto;
import com.ass.dtomappers.ActivityDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/activities")
@Tag(name = "Activities", description = "The activities players can queue for")
public class ActivityController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private ActivityDtoMapper activityDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "The activities that are on, sorted by name")
    public List<ActivityDto> listEnabledActivities() {
        return queueFacade.listEnabledActivities().stream()
                .map(activityDtoMapper::toDto)
                .toList();
    }
}
