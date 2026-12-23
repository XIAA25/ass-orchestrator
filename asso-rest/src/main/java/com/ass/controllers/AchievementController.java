package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.LeaderboardEntryDto;
import com.ass.dto.PlayerAchievementsDto;
import com.ass.dto.PlayerProfileDto;
import com.ass.dtomappers.LeaderboardDtoMapper;
import com.ass.dtomappers.PlayerAchievementsDtoMapper;
import com.ass.facades.AchievementFacade;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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

    @Autowired
    private LeaderboardDtoMapper leaderboardDtoMapper;

    @GetMapping("/api/achievements")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "One's own balance, and every achievement with one's progress. 409 without the meta-game")
    public PlayerAchievementsDto getAchievements() {
        return playerAchievementsDtoMapper.toDto(achievementFacade.getAchievements(
                currentUserContextHolder.getCurrentUser().id()));
    }

    @GetMapping("/api/achievements/leaderboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Players by permanent achievements, then prestiges. 409 without the meta-game")
    public List<LeaderboardEntryDto> getLeaderboard() {
        return achievementFacade
                .getLeaderboard(currentUserContextHolder.getCurrentUser().id())
                .stream()
                .map(leaderboardDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/api/achievements/players/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "What a player on the leaderboard has; secret ones the caller does not have are only counted")
    public PlayerProfileDto getPlayer(@PathVariable long userId) {
        return leaderboardDtoMapper.toDto(achievementFacade.getPlayer(
                currentUserContextHolder.getCurrentUser().id(), userId));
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
