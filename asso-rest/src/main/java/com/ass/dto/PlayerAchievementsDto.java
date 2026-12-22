package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

@RecordBuilder
public record PlayerAchievementsDto(
        long balance, PrestigeProgressDto prestige, List<AchievementProgressDto> achievements) {}
