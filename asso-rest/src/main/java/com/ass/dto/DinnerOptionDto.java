package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record DinnerOptionDto(long restaurantId, String name, String mapsUrl, boolean shortlisted, int points) {}
