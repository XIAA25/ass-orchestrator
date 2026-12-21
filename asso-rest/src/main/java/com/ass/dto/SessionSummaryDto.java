package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** @param totals sorted by username, then activity name */
@RecordBuilder
public record SessionSummaryDto(ArcadeSessionDto session, List<PlayerCycleTotalsDto> totals) {}
