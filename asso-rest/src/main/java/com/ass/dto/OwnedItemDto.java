package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

@RecordBuilder
public record OwnedItemDto(
        long id, String name, String description, long rarityId, String imageUrl, Instant unlockedAt) {}
