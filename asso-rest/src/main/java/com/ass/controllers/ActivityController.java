package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.ActivityDto;
import com.ass.dto.UpdateActivityOrderRequestDto;
import com.ass.dtomappers.ActivityDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/activities")
@Tag(name = "Activities", description = "The activities players can queue for")
public class ActivityController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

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

    @PutMapping("/order")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Choose the order in which you see the activities on the board",
            description = "Replaces your whole order. Activities you leave out come last, sorted by name")
    public void updateActivityOrder(@Valid @RequestBody UpdateActivityOrderRequestDto updateActivityOrderRequestDto) {
        queueFacade.updateActivityOrder(
                currentUserContextHolder.getCurrentUser().id(), updateActivityOrderRequestDto.activityIds());
    }
}
