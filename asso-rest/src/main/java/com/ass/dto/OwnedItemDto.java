package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;
import java.time.Instant;

@RecordBuilder
public record OwnedItemDto(
        long id,
        String name,
        String description,
        long rarityId,
        String imageUrl,

        @Schema(description = "Who created it from a creation; null for one the admin added", nullable = true)
        String author,

        Instant unlockedAt) {}
