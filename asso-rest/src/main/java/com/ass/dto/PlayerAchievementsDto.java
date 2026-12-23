package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** @param secretsLeft how many secret achievements the player can still unlock */
@RecordBuilder
public record PlayerAchievementsDto(
        long balance, PrestigeProgressDto prestige, List<AchievementProgressDto> achievements, int secretsLeft) {}
