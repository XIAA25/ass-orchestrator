package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** A player as shown in a queue. {@code playStartedAt} is set while playing, {@code offerExpiresAt} while offered. */
@RecordBuilder
public record QueuePlayer(long userId, String username, int skipCount, Instant offerExpiresAt, Instant playStartedAt) {}
