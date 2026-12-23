package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * How far a player is with one rarity.
 *
 * @param items how many items have this rarity
 * @param owned how many of those the player has
 */
@RecordBuilder
public record CollectionRarity(Rarity rarity, int items, int owned) {}
