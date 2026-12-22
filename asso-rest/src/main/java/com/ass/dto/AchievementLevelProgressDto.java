package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * @param reward what it paid, or will pay
 * @param unlockedAt null while the player does not have it
 */
@RecordBuilder
public record AchievementLevelProgressDto(int threshold, int reward, Instant unlockedAt) {}
