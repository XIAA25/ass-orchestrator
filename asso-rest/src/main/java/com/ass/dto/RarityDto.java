package com.ass.dto;

import com.ass.domain.gacha.RarityEffect;
import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record RarityDto(
        long id,
        String name,
        @Schema(example = "#f0a020") String color,
        RarityEffect effect,

        @Schema(example = "3800", description = "In hundredths of a percent: 3800 is 38%")
        int pullChance,

        @Schema(example = "2000", description = "In hundredths of a percent: 2000 is 20%")
        int maxCreationChance,

        @Schema(example = "5", description = "What a duplicate is sold for")
        int duplicateCoins,

        @Schema(example = "74", description = "How many items have this rarity")
        int items,

        @Schema(description = "The creations of all players waiting for it, lost when it is removed")
        int waitingCreations) {}
