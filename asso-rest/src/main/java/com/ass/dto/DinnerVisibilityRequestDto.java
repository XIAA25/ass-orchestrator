package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import jakarta.validation.constraints.NotNull;

@RecordBuilder
public record DinnerVisibilityRequestDto(@NotNull Boolean hidden) {}
