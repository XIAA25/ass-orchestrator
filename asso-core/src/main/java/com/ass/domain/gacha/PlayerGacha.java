package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;
import java.util.List;

/**
 * What a player needs to know to pull.
 *
 * @param freePulls used before the balance
 * @param bonusPercent how many percent more duplicates pay them, by their prestiges
 * @param nextBonusPercent the same after one more prestige; equal when more prestiges add nothing
 * @param rarities from the most common to the rarest
 */
@RecordBuilder
public record PlayerGacha(
        BigDecimal balance,
        int freePulls,
        int bonusPercent,
        int nextBonusPercent,
        GachaSettings gachaSettings,
        List<RarityProgress> rarities) {}
