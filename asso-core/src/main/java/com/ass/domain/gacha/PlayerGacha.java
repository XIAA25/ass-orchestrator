package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * What a player needs to know to pull.
 *
 * @param freePulls used before the balance
 * @param rarities from the most common to the rarest
 */
@RecordBuilder
public record PlayerGacha(long balance, int freePulls, GachaSettings gachaSettings, List<RarityProgress> rarities) {}
