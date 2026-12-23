package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.time.Instant;

/** An item in a player's collection. */
@RecordBuilder
public record OwnedItem(GachaItem item, Instant unlockedAt) {}
