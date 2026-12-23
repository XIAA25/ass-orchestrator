package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** What a player needs to know to pull; the rarities from the most common to the rarest. */
@RecordBuilder
public record PlayerGacha(long balance, GachaSettings gachaSettings, List<RarityProgress> rarities) {}
