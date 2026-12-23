package com.ass.dto;

import com.ass.domain.gacha.RarityEffect;
import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record UpdateRarityRequestDto(
        @Schema(description = "Left out for a new rarity") Long id,

        @NotNull @Schema(example = "Legendary", description = "1-30 characters, unique ignoring case")
        String name,

        @NotNull @Schema(example = "#f0a020") String color,

        @NotNull RarityEffect effect,

        @NotNull @Schema(example = "3800", description = "In hundredths of a percent; together exactly 10000")
        Integer pullChance,

        @NotNull @Schema(example = "2000", description = "In hundredths of a percent, 0-10000")
        Integer maxCreationChance,

        @NotNull @Schema(example = "5", description = "What a duplicate is sold for, 0-1000000")
        Integer duplicateCoins) {}
