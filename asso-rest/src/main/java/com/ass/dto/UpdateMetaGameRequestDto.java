package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record UpdateMetaGameRequestDto(
        // Boolean, not boolean: a missing choice is a validation error, never "off".
        @NotNull @Schema(example = "true", description = "Take part in the meta-game: gacha and achievements together")
        Boolean metaGameOptIn) {}
