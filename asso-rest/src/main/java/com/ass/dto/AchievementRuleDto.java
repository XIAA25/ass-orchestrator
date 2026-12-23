package com.ass.dto;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** @param unlockedThresholds the levels somebody has: they stay, and what the rule counts is then fixed */
@RecordBuilder
public record AchievementRuleDto(
        Long id,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        boolean resetsAfterPrestige,
        boolean secret,
        List<AchievementLevelDto> levels,
        boolean enabled,
        List<Integer> unlockedThresholds) {}
