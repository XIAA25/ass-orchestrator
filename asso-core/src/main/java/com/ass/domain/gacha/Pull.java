package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;

/**
 * What one pull gave.
 *
 * @param item null for a creation
 * @param coins what a duplicate was sold for, prestige bonus included; otherwise 0
 */
@RecordBuilder
public record Pull(PullKind kind, long rarityId, GachaItem item, BigDecimal coins) {}
