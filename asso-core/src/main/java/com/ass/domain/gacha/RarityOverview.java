package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * @param items how many items have this rarity
 * @param waitingCreations how many creations of it wait with all players together: lost when it is removed
 */
@RecordBuilder
public record RarityOverview(Rarity rarity, int items, int waitingCreations) {}
