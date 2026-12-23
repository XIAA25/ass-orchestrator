package com.ass.controllers;

import com.ass.dto.QueueSettingsDto;
import com.ass.dto.UpdateQueueSettingsRequestDto;
import com.ass.dtomappers.QueueSettingsDtoMapper;
import com.ass.dtomappers.UpdateQueueSettingsRequestDtoMapper;
import com.ass.facades.QueueFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/settings/queue")
@Tag(
        name = "Settings (admin)",
        description = "The queue's settings: accept times, cooldown, maximum catch-up, coins per cycle")
public class AdminQueueSettingsController {

    @Autowired
    private QueueFacade queueFacade;

    @Autowired
    private QueueSettingsDtoMapper queueSettingsDtoMapper;

    @Autowired
    private UpdateQueueSettingsRequestDtoMapper updateQueueSettingsRequestDtoMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "The queue's settings")
    public QueueSettingsDto get() {
        return queueSettingsDtoMapper.toDto(queueFacade.getQueueSettings());
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace the queue's settings; they apply from the next offer, cooldown or join")
    public QueueSettingsDto update(@Valid @RequestBody UpdateQueueSettingsRequestDto updateQueueSettingsRequestDto) {
        return queueSettingsDtoMapper.toDto(queueFacade.updateQueueSettings(
                updateQueueSettingsRequestDtoMapper.toDomain(updateQueueSettingsRequestDto)));
    }
}
