package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

/**
 * @param now the server's time: compute timers and countdowns against it, not against the device clock
 * @param waiting in queue order
 */
@RecordBuilder
public record ActivityQueueDto(
        long activityId,
        Instant now,
        List<QueuePlayerDto> playing,
        List<QueuePlayerDto> offered,
        List<QueuePlayerDto> waiting) {}
