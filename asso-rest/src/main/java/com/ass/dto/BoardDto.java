package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

/**
 * Everything the main screen shows, read at one moment.
 *
 * @param now the server's time: compute timers from it, not from the device's clock
 * @param pausedSince set while the queues are paused (timers then stand still at this moment)
 * @param session the running session, or null when none runs (the queues are then closed)
 * @param activities the activities that are on, sorted by name
 */
@RecordBuilder
public record BoardDto(Instant now, Instant pausedSince, ArcadeSessionDto session, List<BoardActivityDto> activities) {}
