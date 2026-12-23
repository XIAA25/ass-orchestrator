package com.ass.dto;

import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param scope null for a statistic that is not about activities
 * @param activityName null when it is not about one activity
 * @param threshold what the statistic reached
 * @param reward what it paid
 */
@RecordBuilder
public record UnseenUnlockDto(
        long unlockId,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        String activityName,
        int threshold,
        int reward) {}
