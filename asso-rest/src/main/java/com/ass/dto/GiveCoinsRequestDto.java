package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record GiveCoinsRequestDto(
        @NotNull @Schema(example = "500", description = "In the arcade's currency, 1-1000000")
        Integer amount) {}
