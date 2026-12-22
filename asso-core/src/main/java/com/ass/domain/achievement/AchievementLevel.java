package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * One step of a rule.
 *
 * @param id null for a level that is not stored yet
 * @param threshold what the statistic must reach
 * @param reward what unlocking it pays, in the arcade's currency
 */
@RecordBuilder
public record AchievementLevel(Long id, int threshold, int reward) {}
