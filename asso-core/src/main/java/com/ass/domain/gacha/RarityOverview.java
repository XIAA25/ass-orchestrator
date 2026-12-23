package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;

/** @param items how many items have this rarity */
@RecordBuilder
public record RarityOverview(Rarity rarity, int items) {}
