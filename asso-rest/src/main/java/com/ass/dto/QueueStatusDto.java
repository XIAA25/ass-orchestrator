package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** @param pausedSince when the queues were paused; null while they run */
@RecordBuilder
public record QueueStatusDto(boolean paused, Instant pausedSince) {}
