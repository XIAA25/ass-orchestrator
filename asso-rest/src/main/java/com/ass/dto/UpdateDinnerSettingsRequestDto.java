package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Value rules live in asso-dinner; @NotNull only rejects missing fields early.
@RecordBuilder
public record UpdateDinnerSettingsRequestDto(
        @NotNull @Schema(description = "1-180") Integer votingMinutes,
        @NotNull @Schema(description = "1-180") Integer orderingMinutes) {}
