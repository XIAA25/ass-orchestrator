package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record AdminActivityDto(Long id, String name, int capacity, int minimumCycleSeconds, boolean enabled) {}
