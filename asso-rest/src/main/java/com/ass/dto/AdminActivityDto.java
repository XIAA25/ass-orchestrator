package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param coinsPerCycle what a counted cycle pays, or null for the default from the settings */
@RecordBuilder
public record AdminActivityDto(
        Long id, String name, int capacity, int minimumCycleSeconds, Integer coinsPerCycle, boolean enabled) {}
