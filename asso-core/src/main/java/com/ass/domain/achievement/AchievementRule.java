package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * What the admin writes: "[statistic] on [scope] reaches [levels]". Each level, on each activity it counts for, is one
 * achievement (glossary). Never deleted, only switched off.
 *
 * @param scope null for a statistic that is not about activities
 * @param activityId only set when the scope is one activity
 * @param resetsAfterPrestige repeatable: counts since the player's last prestige, and each level can be unlocked once per
 *     run. Otherwise permanent: the all-time total, unlocked once
 * @param secret only players who have one of its achievements see what that one is; permanent rules only
 * @param levels lowest threshold first
 */
@RecordBuilder
public record AchievementRule(
        Long id,
        String name,
        AchievementStatistic statistic,
        AchievementScope scope,
        Long activityId,
        boolean resetsAfterPrestige,
        boolean secret,
        List<AchievementLevel> levels,
        boolean enabled) {}
