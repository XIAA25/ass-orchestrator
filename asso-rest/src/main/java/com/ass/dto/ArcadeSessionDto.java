package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** @param endedAt null while the session runs */
@RecordBuilder
public record ArcadeSessionDto(Long id, Instant startedAt, Instant endedAt, boolean running) {}
