package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * The settings as the admin manages them.
 *
 * @param offeredPerRun how many repeatable achievements there are to unlock in a run now. Below the threshold, nobody can
 *     prestige.
 */
@RecordBuilder
public record AchievementSettingsOverview(AchievementSettings achievementSettings, int offeredPerRun) {}
