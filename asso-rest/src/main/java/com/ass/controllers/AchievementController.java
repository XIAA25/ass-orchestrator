package com.ass.controllers;

import com.ass.contextholder.CurrentUserContextHolder;
import com.ass.dto.LeaderboardEntryDto;
import com.ass.dto.MarkUnlocksSeenRequestDto;
import com.ass.dto.PlayerAchievementsDto;
import com.ass.dto.PlayerProfileDto;
import com.ass.dto.UnseenUnlockDto;
import com.ass.dtomappers.LeaderboardDtoMapper;
import com.ass.dtomappers.PlayerAchievementsDtoMapper;
import com.ass.dtomappers.UnseenUnlockDtoMapper;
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
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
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

    @Autowired
    private UnseenUnlockDtoMapper unseenUnlockDtoMapper;

    @GetMapping("/api/achievements")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "One's own balance, and every achievement with one's progress. 409 without the meta-game")
    public PlayerAchievementsDto getAchievements() {
        return playerAchievementsDtoMapper.toDto(achievementFacade.getAchievements(
                currentUserContextHolder.getCurrentUser().id()));
    }

    @GetMapping("/api/achievements/unseen")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "What one unlocked and did not mark as seen yet, newest first. 409 without the meta-game")
    public List<UnseenUnlockDto> listUnseenUnlocks() {
        return achievementFacade
                .listUnseenUnlocks(currentUserContextHolder.getCurrentUser().id())
                .stream()
                .map(unseenUnlockDtoMapper::toDto)
                .toList();
    }

    @PostMapping("/api/achievements/seen")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @Operation(summary = "Mark one's own unlocks as seen, up to and including this one. 409 without the meta-game")
    public void markUnlocksSeen(@Valid @RequestBody MarkUnlocksSeenRequestDto markUnlocksSeenRequestDto) {
        achievementFacade.markUnlocksSeen(
                currentUserContextHolder.getCurrentUser().id(), markUnlocksSeenRequestDto.lastUnlockId());
    }

    @GetMapping("/api/achievements/leaderboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(
            summary = "Players by permanent achievements, equal ones by who got there first. 409 without the meta-game")
    public List<LeaderboardEntryDto> getAchievementLeaderboard() {
        return achievementFacade
                .getAchievementLeaderboard(
                        currentUserContextHolder.getCurrentUser().id())
                .stream()
                .map(leaderboardDtoMapper::toDto)
                .toList();
    }

    @GetMapping("/api/achievements/prestige-leaderboard")
    @PreAuthorize("hasAnyRole('ADMIN', 'PLAYER')")
    @Operation(summary = "Players by prestiges, equal ones by who got there first. 409 without the meta-game")
    public List<LeaderboardEntryDto> getPrestigeLeaderboard() {
        return achievementFacade
                .getPrestigeLeaderboard(
                        currentUserContextHolder.getCurrentUser().id())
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
