package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** {@code playStartedAt} is set while playing, {@code offerExpiresAt} while holding a turn offer. */
@RecordBuilder
public record QueuePlayerDto(
        long userId, String username, int skipCount, Instant offerExpiresAt, Instant playStartedAt) {}
