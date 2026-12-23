package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@RecordBuilder
public record UpdateRaritiesRequestDto(
        @NotNull
        @Schema(description = "All of them, from the most common to the rarest; one that is missing is removed")
        List<@NotNull @Valid UpdateRarityRequestDto> rarities) {}
