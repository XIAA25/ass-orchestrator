package com.ass.domain.events;

import com.ass.domain.dinner.DinnerResult;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * People can order from the shortlist.
 *
 * @param userIds who voted, so wants food
 * @param results every restaurant that got points, most first
 */
@RecordBuilder
public record DinnerOrderingOpened(List<Long> userIds, List<DinnerResult> results, long secondsToOrder) {}
