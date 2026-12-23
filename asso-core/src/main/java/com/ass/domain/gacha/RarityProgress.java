package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A rarity as one player sees it.
 *
 * @param items how many items have this rarity
 * @param owned how many of those the player has
 * @param waitingCreations how many items of this rarity the player may still create
 */
@RecordBuilder
public record RarityProgress(Rarity rarity, int items, int owned, int waitingCreations) {}
