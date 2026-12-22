package com.ass.dto;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * @param scope null for a statistic that is not about activities
 * @param activityId null, like the name, when it is not about one activity
 */
@RecordBuilder
public record AchievementProgressDto(
        long ruleId,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        String activityName,
        long value,
        List<AchievementLevelProgressDto> levels) {}
