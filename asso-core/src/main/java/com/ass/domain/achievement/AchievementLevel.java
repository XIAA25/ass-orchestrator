package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * One step of a rule.
 *
 * @param threshold what the statistic must reach
 * @param reward what unlocking it pays, in the arcade's currency
 */
@RecordBuilder
public record AchievementLevel(int threshold, int reward) {}
