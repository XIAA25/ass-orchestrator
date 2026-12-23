package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param averageDuplicateReturn what a pull that is always a duplicate pays back; from the price on, pulls pay for themselves */
@RecordBuilder
public record GachaSettingsDto(int pullPrice, int maxWaitingCreations, double averageDuplicateReturn) {}
