package com.ass.domain.gacha;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.util.List;

/**
 * A player's collection as another player sees it.
 *
 * @param rarities from the most common to the rarest, with how many the player has of each: all the viewer may know about
 *     the items they don't have themselves
 * @param items the latest first, only those the viewer has too
 */
@RecordBuilder
public record PlayerCollection(long userId, String username, List<CollectionRarity> rarities, List<OwnedItem> items) {}
