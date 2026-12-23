package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/** The pulls in order, and where the player stands after them. */
@RecordBuilder
public record PullOutcomeDto(List<PullDto> pulls, PlayerGachaDto gacha) {}
