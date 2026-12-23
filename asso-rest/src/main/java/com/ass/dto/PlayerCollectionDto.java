package com.ass.dto;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * @param rarities from the most common to the rarest
 * @param items only those the viewer has too: the others are only in the counts of the rarities
 */
@RecordBuilder
public record PlayerCollectionDto(
        long userId, String username, List<CollectionRarityDto> rarities, List<OwnedItemDto> items) {}
