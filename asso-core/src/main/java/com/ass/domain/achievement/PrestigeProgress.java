package com.ass.domain.achievement;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * How far a player is towards their next prestige.
 *
 * @param unlocksThisRun repeatable achievements unlocked since the last prestige
 * @param threshold how many of those a prestige takes
 * @param reward what it pays
 */
@RecordBuilder
public record PrestigeProgress(int timesPrestiged, int unlocksThisRun, int threshold, int reward) {}
