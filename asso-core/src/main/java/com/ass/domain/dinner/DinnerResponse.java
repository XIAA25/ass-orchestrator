package com.ass.domain.dinner;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * What one person answered.
 *
 * @param choiceIds the restaurants they voted for, favourite first; empty if they did not vote
 * @param optedOut they want no food
 * @param orderRestaurantId where they order, or null while they have not
 */
@RecordBuilder
public record DinnerResponse(
        long userId, List<Long> choiceIds, boolean optedOut, Long orderRestaurantId, String orderText) {}
