package com.ass.controllers;

import com.ass.dto.AdminActivityDto;
import com.ass.dto.CreateActivityRequestDto;
import com.ass.dto.UpdateActivityRequestDto;
import com.ass.dtomappers.AdminActivityDtoMapper;
import com.ass.dtomappers.CreateActivityRequestDtoMapper;
import com.ass.dtomappers.UpdateActivityRequestDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

// There is deliberately no DELETE: activities are switched off, never deleted (history references their id).
@RestController
@RequestMapping("/api/admin/activities")
@Tag(name = "Activities (admin)", description = "Create and configure activities, and switch them on or off")
public class AdminActivityController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private AdminActivityDtoMapper adminActivityDtoMapper;

    @Autowired
    private CreateActivityRequestDtoMapper createActivityRequestDtoMapper;

    @Autowired
    private UpdateActivityRequestDtoMapper updateActivityRequestDtoMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every activity, on or off, sorted by name")
    public List<AdminActivityDto> listAllActivities() {
        return queueFacade.listAllActivities().stream()
                .map(adminActivityDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "One activity, on or off")
    public AdminActivityDto getActivity(@PathVariable long id) {
        return adminActivityDtoMapper.toDto(queueFacade.getActivity(id));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Create an activity; it starts on")
    public AdminActivityDto createActivity(@Valid @RequestBody CreateActivityRequestDto createActivityRequestDto) {
        return adminActivityDtoMapper.toDto(
                queueFacade.createActivity(createActivityRequestDtoMapper.toDomain(createActivityRequestDto)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace an activity's name, capacity, minimum cycle time, coins per cycle and on/off flag")
    public AdminActivityDto updateActivity(
            @PathVariable long id, @Valid @RequestBody UpdateActivityRequestDto updateActivityRequestDto) {
        return adminActivityDtoMapper.toDto(
                queueFacade.updateActivity(id, updateActivityRequestDtoMapper.toDomain(id, updateActivityRequestDto)));
    }
}
