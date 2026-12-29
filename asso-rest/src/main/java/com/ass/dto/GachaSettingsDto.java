package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param averageDuplicateReturn what a pull that is always a duplicate pays back, without a prestige bonus */
@RecordBuilder
public record GachaSettingsDto(
        int pullPrice,
        int maxWaitingCreations,
        int prestigeBonusPercent,
        int maxBonusPrestiges,
        boolean nsfwPicturesAllowed,
        double averageDuplicateReturn) {}
