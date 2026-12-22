package com.ass.controllers;

import com.ass.dto.AchievementPreviewDto;
import com.ass.dto.AchievementRuleDto;
import com.ass.dto.CreateAchievementRuleRequestDto;
import com.ass.dto.UpdateAchievementRuleRequestDto;
import com.ass.dtomappers.AchievementPreviewDtoMapper;
import com.ass.dtomappers.AchievementRuleDtoMapper;
import com.ass.facades.AchievementFacade;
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

// There is deliberately no DELETE: achievements are switched off, never deleted.
@RestController
@RequestMapping("/api/admin/achievements")
@Tag(name = "Achievements (admin)", description = "Write the achievements, and switch them on or off")
public class AdminAchievementController {

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private AchievementRuleDtoMapper achievementRuleDtoMapper;

    @Autowired
    private AchievementPreviewDtoMapper achievementPreviewDtoMapper;

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Every achievement rule, on or off, sorted by name")
    public List<AchievementRuleDto> listRules() {
        return achievementFacade.listRules().stream()
                .map(achievementRuleDtoMapper::toDto)
                .toList();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Add an achievement rule; it starts on, and is unlocked at once for who already reached it")
    public AchievementRuleDto createRule(
            @Valid @RequestBody CreateAchievementRuleRequestDto createAchievementRuleRequestDto) {
        return achievementRuleDtoMapper.toDto(
                achievementFacade.createRule(achievementRuleDtoMapper.toDomain(createAchievementRuleRequestDto)));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Replace an achievement rule: every field, its levels and the on/off flag")
    public AchievementRuleDto updateRule(
            @PathVariable long id,
            @Valid @RequestBody UpdateAchievementRuleRequestDto updateAchievementRuleRequestDto) {
        return achievementRuleDtoMapper.toDto(
                achievementFacade.updateRule(achievementRuleDtoMapper.toDomain(id, updateAchievementRuleRequestDto)));
    }

    // POST only because the rule travels in the body: a preview changes nothing.
    @PostMapping("/preview")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "What adding this achievement rule would unlock and pay at once")
    public AchievementPreviewDto previewCreate(
            @Valid @RequestBody CreateAchievementRuleRequestDto createAchievementRuleRequestDto) {
        return achievementPreviewDtoMapper.toDto(
                achievementFacade.previewRule(achievementRuleDtoMapper.toDomain(createAchievementRuleRequestDto)));
    }

    @PostMapping("/{id}/preview")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "What this change to an achievement rule would unlock and pay at once")
    public AchievementPreviewDto previewUpdate(
            @PathVariable long id,
            @Valid @RequestBody UpdateAchievementRuleRequestDto updateAchievementRuleRequestDto) {
        return achievementPreviewDtoMapper.toDto(
                achievementFacade.previewRule(achievementRuleDtoMapper.toDomain(id, updateAchievementRuleRequestDto)));
    }
}
