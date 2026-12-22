package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * A rule as the admin manages it.
 *
 * @param unlockedThresholds the levels somebody has. They stay, and once there is one, what the rule counts is fixed.
 */
@RecordBuilder
public record AchievementRuleOverview(AchievementRule achievementRule, List<Integer> unlockedThresholds) {}
