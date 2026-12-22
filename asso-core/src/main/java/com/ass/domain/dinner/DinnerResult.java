package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;

/** A restaurant with the points it got in one poll. */
@RecordBuilder
public record DinnerResult(Restaurant restaurant, boolean shortlisted, int points) {}
