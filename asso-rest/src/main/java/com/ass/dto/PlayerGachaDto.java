package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** The rarities come from the most common to the rarest. */
@RecordBuilder
public record PlayerGachaDto(long balance, int pullPrice, int maxWaitingCreations, List<RarityProgressDto> rarities) {}
