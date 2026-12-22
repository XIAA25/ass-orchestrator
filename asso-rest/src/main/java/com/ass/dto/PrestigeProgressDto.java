package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param unlocksThisRun repeatable achievements unlocked since the last prestige
 * @param threshold how many of those a prestige takes
 * @param reward what it pays
 */
@RecordBuilder
public record PrestigeProgressDto(int timesPrestiged, int unlocksThisRun, int threshold, int reward) {}
