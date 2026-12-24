package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;
import java.util.List;

/**
 * Free pulls are used before the balance. Duplicates pay bonusPercent more, by the player's prestiges, and
 * nextBonusPercent more after one more prestige. The rarities come from the most common to the rarest.
 */
@RecordBuilder
public record PlayerGachaDto(
        BigDecimal balance,
        int freePulls,
        int bonusPercent,
        int nextBonusPercent,
        int pullPrice,
        int maxWaitingCreations,
        List<RarityProgressDto> rarities) {}
