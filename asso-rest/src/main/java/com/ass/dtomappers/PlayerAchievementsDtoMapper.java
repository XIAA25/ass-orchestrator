package com.ass.dtomappers;

import com.ass.domain.achievement.AchievementLevelProgress;
import com.ass.domain.achievement.AchievementProgress;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PrestigeProgress;
import com.ass.dto.AchievementLevelProgressDto;
import com.ass.dto.AchievementLevelProgressDtoBuilder;
import com.ass.dto.AchievementProgressDto;
import com.ass.dto.AchievementProgressDtoBuilder;
import com.ass.dto.PlayerAchievementsDto;
import com.ass.dto.PlayerAchievementsDtoBuilder;
import com.ass.dto.PrestigeProgressDto;
import com.ass.dto.PrestigeProgressDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PlayerAchievementsDtoMapper {

    public PlayerAchievementsDto toDto(PlayerAchievements playerAchievements) {
        return PlayerAchievementsDtoBuilder.builder()
                .balance(playerAchievements.balance())
                .prestige(toPrestigeDto(playerAchievements.prestige()))
                .achievements(playerAchievements.achievements().stream()
                        .map(PlayerAchievementsDtoMapper::toProgressDto)
                        .toList())
                .secretsLeft(playerAchievements.secretsLeft())
                .build();
    }

    private static PrestigeProgressDto toPrestigeDto(PrestigeProgress prestigeProgress) {
        return PrestigeProgressDtoBuilder.builder()
                .timesPrestiged(prestigeProgress.timesPrestiged())
                .unlocksThisRun(prestigeProgress.unlocksThisRun())
                .threshold(prestigeProgress.threshold())
                .reward(prestigeProgress.reward())
                .build();
    }

    private static AchievementProgressDto toProgressDto(AchievementProgress achievementProgress) {
        return AchievementProgressDtoBuilder.builder()
                .ruleId(achievementProgress.ruleId())
                .name(achievementProgress.name())
                .statistic(achievementProgress.statistic())
                .scope(achievementProgress.scope())
                .activityId(achievementProgress.activityId())
                .activityName(achievementProgress.activityName())
                .resetsAfterPrestige(achievementProgress.resetsAfterPrestige())
                .secret(achievementProgress.secret())
                .value(achievementProgress.value())
                .levels(achievementProgress.levels().stream()
                        .map(PlayerAchievementsDtoMapper::toLevelDto)
                        .toList())
                .build();
    }

    static AchievementLevelProgressDto toLevelDto(AchievementLevelProgress achievementLevelProgress) {
        return AchievementLevelProgressDtoBuilder.builder()
                .threshold(achievementLevelProgress.threshold())
                .reward(achievementLevelProgress.reward())
                .unlockedAt(achievementLevelProgress.unlockedAt())
                .build();
    }
}
