package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record PulledItemDto(long id, String name, String description, String imageUrl) {}
