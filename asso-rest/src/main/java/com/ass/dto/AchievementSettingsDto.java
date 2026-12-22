package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param offeredPerRun how many repeatable achievements a run has now; below the threshold, nobody can prestige */
@RecordBuilder
public record AchievementSettingsDto(int prestigeThreshold, int prestigeReward, int offeredPerRun) {}
