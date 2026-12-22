package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;

/** The length of each phase of the next poll. */
@RecordBuilder
public record DinnerSettings(int votingMinutes, int orderingMinutes) {}
