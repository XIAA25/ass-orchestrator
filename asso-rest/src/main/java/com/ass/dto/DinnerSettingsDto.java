package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record DinnerSettingsDto(int votingMinutes, int orderingMinutes) {}
