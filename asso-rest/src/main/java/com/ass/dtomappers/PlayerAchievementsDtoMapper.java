package com.ass.dtomappers;

import com.ass.domain.achievement.AchievementLevelProgress;
import com.ass.domain.achievement.AchievementProgress;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.dto.AchievementLevelProgressDto;
import com.ass.dto.AchievementLevelProgressDtoBuilder;
import com.ass.dto.AchievementProgressDto;
import com.ass.dto.AchievementProgressDtoBuilder;
import com.ass.dto.PlayerAchievementsDto;
import com.ass.dto.PlayerAchievementsDtoBuilder;
import org.springframework.stereotype.Component;

// Response-only DTO: maps outbound only.
@Component
public class PlayerAchievementsDtoMapper {

    public PlayerAchievementsDto toDto(PlayerAchievements playerAchievements) {
        return PlayerAchievementsDtoBuilder.builder()
                .balance(playerAchievements.balance())
                .achievements(playerAchievements.achievements().stream()
                        .map(PlayerAchievementsDtoMapper::toProgressDto)
                        .toList())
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
                .value(achievementProgress.value())
                .levels(achievementProgress.levels().stream()
                        .map(PlayerAchievementsDtoMapper::toLevelDto)
                        .toList())
                .build();
    }

    private static AchievementLevelProgressDto toLevelDto(AchievementLevelProgress achievementLevelProgress) {
        return AchievementLevelProgressDtoBuilder.builder()
                .threshold(achievementLevelProgress.threshold())
                .reward(achievementLevelProgress.reward())
                .unlockedAt(achievementLevelProgress.unlockedAt())
                .build();
    }
}
