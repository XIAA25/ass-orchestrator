package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.PlayerAchievementsDto;
import com.ass.dtomappers.PlayerAchievementsDtoMapper;
import com.ass.facades.AchievementFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Achievements")
public class AchievementController {

    @Autowired
    private CurrentUserContextHolder currentUserContextHolder;

    @Autowired
    private AchievementFacade achievementFacade;

    @Autowired
    private PlayerAchievementsDtoMapper playerAchievementsDtoMapper;

    @GetMapping("/api/achievements")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "One's own balance, and every achievement with one's progress. 409 without the meta-game")
    public PlayerAchievementsDto getAchievements() {
        return playerAchievementsDtoMapper.toDto(achievementFacade.getAchievements(
                currentUserContextHolder.getCurrentUser().id()));
    }

    @PostMapping("/api/achievements/prestige")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Prestige: get paid and start a new run. Answers like GET /api/achievements; 409 when too early")
    public PlayerAchievementsDto prestige() {
        return playerAchievementsDtoMapper.toDto(achievementFacade.prestige(
                currentUserContextHolder.getCurrentUser().id()));
    }
}
