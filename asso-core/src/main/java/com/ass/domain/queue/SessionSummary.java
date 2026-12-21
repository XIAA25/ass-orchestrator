package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * A session with each player's cycles and play time per activity. Calculated from the session's counted
 * plays, never stored: a new session starts at zero by construction.
 *
 * @param totals sorted by username, then activity name
 */
@RecordBuilder
public record SessionSummary(ArcadeSession session, List<PlayerCycleTotals> totals) {}
