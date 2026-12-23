package com.ass.dto;

import com.ass.domain.gacha.PullKind;
import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;

/**
 * @param item null for a creation
 * @param coins what a duplicate was sold for, prestige bonus included; otherwise 0
 */
@RecordBuilder
public record PullDto(PullKind kind, long rarityId, PulledItemDto item, BigDecimal coins) {}
