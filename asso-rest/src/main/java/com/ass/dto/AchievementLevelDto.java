package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Used in requests and responses. Value rules live in asso-achievements; @NotNull only rejects missing fields early.
@RecordBuilder
public record AchievementLevelDto(
        @NotNull @Schema(example = "10", description = "What the statistic must reach, 1-1000000")
        Integer threshold,

        @NotNull @Schema(example = "500", description = "What unlocking it pays, 1-1000000")
        Integer reward) {}
