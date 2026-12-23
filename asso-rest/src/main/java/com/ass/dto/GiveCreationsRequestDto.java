package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record GiveCreationsRequestDto(
        @NotNull Long rarityId,

        @NotNull @Schema(example = "5", description = "1-100")
        Integer amount) {}
