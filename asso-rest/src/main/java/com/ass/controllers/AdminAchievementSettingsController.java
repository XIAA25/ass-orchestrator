package com.ass.controllers;

import com.ass.dto.AchievementSettingsDto;
import com.ass.dto.UpdateAchievementSettingsRequestDto;
import com.ass.dtomappers.AchievementSettingsDtoMapper;
import com.ass.facades.AchievementFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Achievements (admin)")
public class AdminAchievementSettingsController {

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private AchievementSettingsDtoMapper achievementSettingsDtoMapper;

    @GetMapping("/api/admin/settings/achievements")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "The prestige settings, and how many repeatable achievements a run offers")
    public AchievementSettingsDto getSettings() {
        return achievementSettingsDtoMapper.toDto(achievementFacade.getSettings());
    }

    @PutMapping("/api/admin/settings/achievements")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace the prestige settings; they apply at once")
    public AchievementSettingsDto updateSettings(
            @Valid @RequestBody UpdateAchievementSettingsRequestDto updateAchievementSettingsRequestDto) {
        return achievementSettingsDtoMapper.toDto(achievementFacade.updateSettings(
                achievementSettingsDtoMapper.toDomain(updateAchievementSettingsRequestDto)));
    }
}
