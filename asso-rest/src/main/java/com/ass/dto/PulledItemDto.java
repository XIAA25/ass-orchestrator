package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record PulledItemDto(
        long id,
        String name,
        String description,
        String imageUrl,

        @Schema(description = "Who created it from a creation; null for one the admin added", nullable = true)
        String author) {}
