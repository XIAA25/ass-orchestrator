package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** @param hiddenSecrets how many secret achievements they have that the viewer does not: nothing else is said of those */
@RecordBuilder
public record PlayerProfileDto(
        long userId,
        String username,
        int permanentAchievements,
        int timesPrestiged,
        List<UnlockedAchievementDto> achievements,
        int hiddenSecrets) {}
