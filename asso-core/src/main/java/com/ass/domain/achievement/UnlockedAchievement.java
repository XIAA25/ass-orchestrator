package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * What another player unlocked of a rule, on one activity when it counts per activity. Without their totals: those could
 * hint at a secret level.
 *
 * @param scope null for a statistic that is not about activities
 * @param activityId null when it is not about one activity
 * @param levels lowest first, only those they have
 */
@RecordBuilder
public record UnlockedAchievement(
        long ruleId,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        String activityName,
        boolean resetsAfterPrestige,
        boolean secret,
        List<AchievementLevelProgress> levels) {}
