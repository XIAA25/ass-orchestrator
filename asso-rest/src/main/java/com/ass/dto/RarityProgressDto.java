package com.ass.dto;

import com.ass.domain.gacha.RarityEffect;
import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A rarity as the logged-in player sees it.
 *
 * @param pullChance in hundredths of a percent: 3800 is 38%
 * @param items how many items have this rarity
 * @param owned how many of those the player has
 */
@RecordBuilder
public record RarityProgressDto(
        long id,
        String name,
        String color,
        RarityEffect effect,
        int pullChance,
        int items,
        int owned,
        int waitingCreations) {}
