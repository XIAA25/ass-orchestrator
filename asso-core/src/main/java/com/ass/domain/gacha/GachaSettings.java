package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param pullPrice what one pull costs, in the arcade's currency
 * @param maxWaitingCreations with this many creations waiting, a player can't pull until they used some
 */
@RecordBuilder
public record GachaSettings(int pullPrice, int maxWaitingCreations) {}
