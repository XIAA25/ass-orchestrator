package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/**
 * One dinner: people rank restaurants, then order from the shortlist.
 *
 * @param orderingEndsAt while voting, when ordering would end if voting runs its full time
 * @param hidden only admins see it, and nobody can answer
 */
@RecordBuilder
public record DinnerPoll(Long id, DinnerPhase phase, Instant votingEndsAt, Instant orderingEndsAt, boolean hidden) {}
