package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * An achievement a player got and has not been told about yet, or not closed the notice of.
 *
 * @param scope null for a statistic that is not about activities
 * @param activityName null when it is not about one activity
 * @param threshold what the statistic reached
 * @param reward what it paid
 */
@RecordBuilder
public record UnseenUnlock(
        long unlockId,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        String activityName,
        int threshold,
        int reward) {}
