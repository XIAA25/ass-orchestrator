package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

/**
 * The state of one activity's queue.
 *
 * @param now the server's time, so clients can show timers that are correct despite their own clock
 * @param waiting in queue order
 */
@RecordBuilder
public record ActivityQueue(
        long activityId,
        Instant now,
        List<QueuePlayer> playing,
        List<QueuePlayer> offered,
        List<QueuePlayer> waiting) {}
