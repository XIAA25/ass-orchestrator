package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

/**
 * Everything the main screen shows, read at one moment: every activity that is on, with its queue.
 *
 * @param now the server's time, so clients can show timers that are correct despite their own clock
 * @param pausedSince when the queues were paused, or null while they run
 * @param session the running session, or null when none runs (the queues are then closed)
 * @param activities the activities that are on, sorted by name
 */
@RecordBuilder
public record Board(Instant now, Instant pausedSince, ArcadeSession session, List<BoardActivity> activities) {}
