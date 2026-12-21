package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;

@RecordBuilder
public record UserDto(Long id, String username, String role, boolean gachaOptIn, boolean achievementsOptIn) {}
