package com.ass.dtomappers;

import com.ass.domain.achievement.LeaderboardEntry;
import com.ass.domain.achievement.PlayerProfile;
import com.ass.domain.achievement.UnlockedAchievement;
import com.ass.dto.LeaderboardEntryDto;
import com.ass.dto.LeaderboardEntryDtoBuilder;
import com.ass.dto.PlayerProfileDto;
import com.ass.dto.PlayerProfileDtoBuilder;
import com.ass.dto.UnlockedAchievementDto;
import com.ass.dto.UnlockedAchievementDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTOs: maps outbound only.
@Component
public class LeaderboardDtoMapper {

    public LeaderboardEntryDto toDto(LeaderboardEntry leaderboardEntry) {
        return LeaderboardEntryDtoBuilder.builder()
                .rank(leaderboardEntry.rank())
                .userId(leaderboardEntry.userId())
                .username(leaderboardEntry.username())
                .permanentAchievements(leaderboardEntry.permanentAchievements())
                .timesPrestiged(leaderboardEntry.timesPrestiged())
                .build();
    }

    public PlayerProfileDto toDto(PlayerProfile playerProfile) {
        return PlayerProfileDtoBuilder.builder()
                .userId(playerProfile.userId())
                .username(playerProfile.username())
                .permanentAchievements(playerProfile.permanentAchievements())
                .timesPrestiged(playerProfile.timesPrestiged())
                .achievements(playerProfile.achievements().stream()
                        .map(LeaderboardDtoMapper::toUnlockedDto)
                        .toList())
                .hiddenSecrets(playerProfile.hiddenSecrets())
                .build();
    }

    private static UnlockedAchievementDto toUnlockedDto(UnlockedAchievement unlockedAchievement) {
        return UnlockedAchievementDtoBuilder.builder()
                .ruleId(unlockedAchievement.ruleId())
                .name(unlockedAchievement.name())
                .statistic(unlockedAchievement.statistic())
                .scope(unlockedAchievement.scope())
                .activityId(unlockedAchievement.activityId())
                .activityName(unlockedAchievement.activityName())
                .resetsAfterPrestige(unlockedAchievement.resetsAfterPrestige())
                .secret(unlockedAchievement.secret())
                .levels(unlockedAchievement.levels().stream()
                        .map(PlayerAchievementsDtoMapper::toLevelDto)
                        .toList())
                .build();
    }
}
