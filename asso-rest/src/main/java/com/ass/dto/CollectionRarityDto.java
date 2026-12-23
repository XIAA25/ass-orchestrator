package com.ass.dto;

import com.ass.domain.gacha.RarityEffect;
import io.soabase.recordbuilder.core.RecordBuilder;

/** @param owned how many of this rarity's items the player has */
@RecordBuilder
public record CollectionRarityDto(long id, String name, String color, RarityEffect effect, int items, int owned) {}
