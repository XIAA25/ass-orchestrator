package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/** What saving a rule would unlock at once: how many achievements, for how many players, paying how much in total. */
@RecordBuilder
public record AchievementPreview(int achievements, int players, long reward) {}
