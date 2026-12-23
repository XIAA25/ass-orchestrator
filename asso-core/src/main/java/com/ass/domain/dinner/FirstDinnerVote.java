package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** A dinner poll in which this user voted before anybody else. */
@RecordBuilder
public record FirstDinnerVote(long userId, Instant votedAt) {}
