package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param prestigeThreshold how many repeatable achievements a player unlocks in a run before they can prestige
 * @param prestigeReward what a prestige pays, in the arcade's currency
 */
@RecordBuilder
public record AchievementSettings(int prestigeThreshold, int prestigeReward) {}
