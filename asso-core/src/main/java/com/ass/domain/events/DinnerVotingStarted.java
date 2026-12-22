package com.ass.domain.events;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * People can vote for a restaurant.
 *
 * @param seenSince whoever had the page open since then is considered around
 */
@RecordBuilder
public record DinnerVotingStarted(Instant seenSince, long secondsToVote) {}
