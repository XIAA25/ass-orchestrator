package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

@RecordBuilder
public record UpdateActivityOrderRequestDto(
        @NotNull
        @Schema(
                example = "[3, 1, 2]",
                description = "Activity ids, first to last, each at most once. Empty: back to sorted by name")
        List<@NotNull Long> activityIds) {}
