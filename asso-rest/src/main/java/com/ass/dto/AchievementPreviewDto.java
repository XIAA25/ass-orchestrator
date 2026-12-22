package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record AchievementPreviewDto(int achievements, int players, long reward) {}
