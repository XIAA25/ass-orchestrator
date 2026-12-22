package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;

/** A person who answered, with their answer. */
@RecordBuilder
public record DinnerParticipant(String username, DinnerResponse response) {}
