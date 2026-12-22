package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

// Value rules live in asso-dinner; @NotNull only rejects missing fields early.
@RecordBuilder
public record UpdateRestaurantRequestDto(
        @NotNull @Schema(description = "1-80 characters, unique ignoring case")
        String name,

        @Schema(description = "A web address, at most 500 characters; null: none")
        String mapsUrl,

        @NotNull Boolean enabled) {}
