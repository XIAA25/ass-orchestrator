package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** One gathering at the home arcade (glossary: session). {@code endedAt} is null while it runs. */
@RecordBuilder
public record ArcadeSession(Long id, Instant startedAt, Instant endedAt) {}
