package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * @param logoUrl where to load the logo from, or null when there is none. A new logo gets a new URL, so it can
 *     be cached for good.
 */
@RecordBuilder
public record BrandingDto(
        @Schema(example = "XIAA-play") String name,

        @Schema(example = "#f97316", description = "The main colour, #rrggbb: what players act on")
        String primaryColor,

        @Schema(example = "#5b4bff", description = "The second colour, #rrggbb: information accents")
        String secondaryColor,

        @Schema(example = "XIAA-dollars", description = "What the arcade calls its currency")
        String currencyName,

        @Schema(example = "/api/images/12") String logoUrl) {}
