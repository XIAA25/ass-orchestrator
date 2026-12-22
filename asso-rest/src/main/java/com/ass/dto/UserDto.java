package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** @param bannedAt when an admin banned them, or null */
@RecordBuilder
public record UserDto(Long id, String username, String role, boolean metaGameOptIn, Instant bannedAt) {}
