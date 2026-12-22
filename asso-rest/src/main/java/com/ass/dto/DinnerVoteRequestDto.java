package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotNull;
import java.util.List;

// Value rules live in asso-dinner; @NotNull only rejects missing fields early.
@RecordBuilder
public record DinnerVoteRequestDto(
        @NotNull @Schema(description = "One to three, favourite first")
        List<@NotNull Long> restaurantIds) {}
