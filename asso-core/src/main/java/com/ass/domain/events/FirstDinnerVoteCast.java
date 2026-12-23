package com.ass.domain.events;

import io.soabase.recordbuilder.core.RecordBuilder;

/** This user was the first to vote in a dinner poll. */
@RecordBuilder
public record FirstDinnerVoteCast(long userId) {}
