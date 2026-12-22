package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record UpdateBrandingRequestDto(
        @NotNull @Schema(example = "XIAA-play", description = "The arcade's name, 1-40 characters")
        String name,

        @NotNull @Schema(example = "#f97316", description = "The main colour, #rrggbb: what players act on")
        String primaryColor,

        @NotNull @Schema(example = "#5b4bff", description = "The second colour, #rrggbb: information accents")
        String secondaryColor,

        @NotNull @Schema(example = "XIAA-dollars", description = "What the arcade calls its currency, 1-30 characters")
        String currencyName) {}
