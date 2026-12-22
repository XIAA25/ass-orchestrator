package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Value rules live in asso-achievements; @NotNull only rejects missing fields early.
@RecordBuilder
public record UpdateAchievementSettingsRequestDto(
        @NotNull @Schema(description = "1-1000") Integer prestigeThreshold,
        @NotNull @Schema(description = "1-1000000") Integer prestigeReward) {}
