package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;
import java.util.List;

/** @param secretsLeft how many secret achievements the player can still unlock */
@RecordBuilder
public record PlayerAchievementsDto(
        BigDecimal balance, PrestigeProgressDto prestige, List<AchievementProgressDto> achievements, int secretsLeft) {}
