package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * How far a player is with a rule, on one activity when it counts per activity.
 *
 * @param scope null for a statistic that is not about activities
 * @param activityId null when it is not about one activity
 * @param resetsAfterPrestige then the value and the levels are those of the current run
 * @param value the statistic now
 * @param secret then the levels are only those the player has
 * @param levels lowest first; only those the player has when nothing more can be unlocked
 */
@RecordBuilder
public record AchievementProgress(
        long ruleId,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        String activityName,
        boolean resetsAfterPrestige,
        boolean secret,
        long value,
        List<AchievementLevelProgress> levels) {}
