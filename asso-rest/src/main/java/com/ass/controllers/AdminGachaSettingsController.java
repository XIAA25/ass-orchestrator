package com.ass.controllers;

import com.ass.dto.GachaSettingsDto;
import com.ass.dto.UpdateGachaSettingsRequestDto;
import com.ass.dtomappers.GachaSettingsDtoMapper;
import com.ass.facades.GachaFacade;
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
@Tag(name = "Gacha (admin)")
public class AdminGachaSettingsController {

    @Autowired
    private GachaFacade gachaFacade;

    @Autowired
    private GachaSettingsDtoMapper gachaSettingsDtoMapper;

    @GetMapping("/api/admin/settings/gacha")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "The price of a pull, the limit on waiting creations, and what duplicates pay back on average")
    public GachaSettingsDto getSettings() {
        return gachaSettingsDtoMapper.toDto(gachaFacade.getSettings());
    }

    @PutMapping("/api/admin/settings/gacha")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace the gacha settings; they apply at once")
    public GachaSettingsDto updateSettings(
            @Valid @RequestBody UpdateGachaSettingsRequestDto updateGachaSettingsRequestDto) {
        return gachaSettingsDtoMapper.toDto(
                gachaFacade.updateSettings(gachaSettingsDtoMapper.toDomain(updateGachaSettingsRequestDto)));
    }
}
