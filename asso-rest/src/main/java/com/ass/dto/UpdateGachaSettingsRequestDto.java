package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Value rules live in asso-gacha; @NotNull only rejects missing fields early.
@RecordBuilder
public record UpdateGachaSettingsRequestDto(
        @NotNull @Schema(description = "1-1000000") Integer pullPrice,
        @NotNull @Schema(description = "1-1000") Integer maxWaitingCreations,
        @NotNull @Schema(description = "0-100") Integer prestigeBonusPercent,
        @NotNull @Schema(description = "0-1000") Integer maxBonusPrestiges,

        @NotNull @Schema(description = "Whether pictures suggested for a new item may be explicit")
        Boolean nsfwPicturesAllowed) {}
