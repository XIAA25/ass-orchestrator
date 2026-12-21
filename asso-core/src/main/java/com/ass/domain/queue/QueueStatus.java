package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** The global state of the queues. {@code pausedSince} is null while they run. */
@RecordBuilder
public record QueueStatus(Instant pausedSince) {}
