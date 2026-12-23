package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** What a player pulled, in order, and where they stand after it. */
@RecordBuilder
public record PullOutcome(List<Pull> pulls, PlayerGacha playerGacha) {}
