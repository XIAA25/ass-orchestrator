package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * A tier of the gacha. The admin decides how many there are and everything about them.
 *
 * @param id null for a new one
 * @param color {@code #rrggbb}
 * @param pullChance the chance that a pull is of this rarity, in hundredths of a percent (3800 is 38%)
 * @param maxCreationChance the chance that such a pull is a creation once every item is discovered, in the same unit
 * @param duplicateCoins what a duplicate is sold for
 */
@RecordBuilder
public record Rarity(
        Long id,
        String name,
        String color,
        RarityEffect effect,
        int pullChance,
        int maxCreationChance,
        int duplicateCoins) {}
