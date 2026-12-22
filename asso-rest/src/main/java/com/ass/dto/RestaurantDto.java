package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record RestaurantDto(long id, String name, String mapsUrl, boolean enabled) {}
