package com.ass.dto;

import com.ass.domain.gacha.GiftKind;
import io.soabase.recordbuilder.core.RecordBuilder;
import io.swagger.v3.oas.annotations.media.Schema;

@RecordBuilder
public record GiftDto(
        long id,
        GiftKind kind,
        int amount,

        @Schema(description = "Of the creations; null for the other kinds", nullable = true)
        String rarityName) {}
