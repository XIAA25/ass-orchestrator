package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record PullRequestDto(
        @NotNull @Schema(example = "10", description = "1-1000")
        Integer count) {}
