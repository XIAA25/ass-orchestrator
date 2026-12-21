package com.ass.controllers;

import com.ass.dto.ActivityQueueDto;
import com.ass.dto.QueueStatusDto;
import com.ass.dtomappers.ActivityQueueDtoMapper;
import com.ass.dtomappers.QueueStatusDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

// While the queues are paused, every action here except resume is refused (409), like players' actions.
@RestController
@Tag(name = "Queue (admin)", description = "Pause and resume the queues, kick, add, prioritize and set players playing")
public class AdminQueueController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueStatusDtoMapper queueStatusDtoMapper;

    @Autowired
    private ActivityQueueDtoMapper activityQueueDtoMapper;

    @PostMapping("/api/admin/queue/pause")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Pause every queue: all queue actions are refused and timers stand still")
    public QueueStatusDto pause() {
        return queueStatusDtoMapper.toDto(queueFacade.pause());
    }

    @PostMapping("/api/admin/queue/resume")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Resume the queues; timers continue where they stood")
    public QueueStatusDto resume() {
        return queueStatusDtoMapper.toDto(queueFacade.resume());
    }

    @PostMapping("/api/admin/activities/{activityId}/queue/kick/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Remove a player from the queue; a play ends and is recorded as kicked")
    public ActivityQueueDto kick(@PathVariable long activityId, @PathVariable long userId) {
        return activityQueueDtoMapper.toDto(queueFacade.kick(activityId, userId));
    }

    @PostMapping("/api/admin/activities/{activityId}/queue/add/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add a player to the queue like a join (fair place), ignoring their courtesy cooldown")
    public ActivityQueueDto add(@PathVariable long activityId, @PathVariable long userId) {
        return activityQueueDtoMapper.toDto(queueFacade.add(activityId, userId));
    }

    @PostMapping("/api/admin/activities/{activityId}/queue/set-playing/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Make a player play now, on a free seat; a play elsewhere ends as a switch")
    public ActivityQueueDto setPlaying(@PathVariable long activityId, @PathVariable long userId) {
        return activityQueueDtoMapper.toDto(queueFacade.setPlaying(activityId, userId));
    }

    @PostMapping("/api/admin/activities/{activityId}/queue/prioritize/{userId}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Move a waiting player to the front of the queue for their next turn")
    public ActivityQueueDto prioritize(@PathVariable long activityId, @PathVariable long userId) {
        return activityQueueDtoMapper.toDto(queueFacade.prioritize(activityId, userId));
    }
}
