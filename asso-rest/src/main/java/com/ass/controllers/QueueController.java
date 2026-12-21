package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.ActivityQueueDto;
import com.ass.dtomappers.ActivityQueueDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

// Every action acts for the logged-in player and returns the activity's updated queue.
@RestController
@RequestMapping("/api/activities/{activityId}/queue")
@Tag(
        name = "Queue",
        description = "Join an activity's queue, accept or skip your turn, and finish playing (fair queue)")
public class QueueController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private ActivityQueueDtoMapper activityQueueDtoMapper;

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Who is playing, who has a turn offer, and who is waiting")
    public ActivityQueueDto getQueue(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.getQueue(activityId));
    }

    @PostMapping("/join")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary =
                    "Join the queue at your fair place (a lower fairness count goes first); a free seat is offered immediately")
    public ActivityQueueDto join(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.join(activityId, currentUserId()));
    }

    @PostMapping("/leave")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Leave while waiting, or decline your turn offer")
    public ActivityQueueDto leave(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.leave(activityId, currentUserId()));
    }

    @PostMapping("/accept")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Accept your turn offer before it expires; your play timer starts")
    public ActivityQueueDto accept(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.accept(activityId, currentUserId()));
    }

    @PostMapping("/skip")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Skip your turn offer: you go behind the next player who can play")
    public ActivityQueueDto skip(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.skip(activityId, currentUserId()));
    }

    @PostMapping("/done")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "End your play; it counts as a cycle if it lasted the activity's minimum cycle time")
    public ActivityQueueDto done(@PathVariable long activityId) {
        return activityQueueDtoMapper.toDto(queueFacade.done(activityId, currentUserId()));
    }

    private long currentUserId() {
        return currentUserContextHolder.getCurrentUser().id();
    }
}
