package com.ass.dto;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

@RecordBuilder
public record AchievementRuleDto(
        Long id,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        List<AchievementLevelDto> levels,
        boolean enabled) {}
