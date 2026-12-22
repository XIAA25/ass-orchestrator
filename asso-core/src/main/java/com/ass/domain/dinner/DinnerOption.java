package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;

/** A restaurant people can vote for in one poll. */
@RecordBuilder
public record DinnerOption(Restaurant restaurant, boolean shortlisted) {}
