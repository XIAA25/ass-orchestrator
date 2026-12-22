package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;
import java.util.List;

/**
 * The current dinner as the screens show it.
 *
 * @param now the server's time, for countdowns
 * @param poll null when there is none to show; the lists are then empty
 * @param results most points first
 * @param participants by name
 */
@RecordBuilder
public record DinnerView(
        Instant now, DinnerPoll poll, List<DinnerResult> results, List<DinnerParticipant> participants) {}
