package com.ass.genericrepositories;

import com.ass.domain.gacha.OwnedItem;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Set;

/** The players' collections. */
public interface OwnedItemCoreRepository {

    /** The latest unlocked first. */
    List<OwnedItem> findByUserId(long userId);

    Set<Long> findItemIdsByUserId(long userId);

    /** The items at least one player has. */
    Set<Long> findDiscoveredItemIds();

    void add(long userId, Collection<Long> itemIds, Instant unlockedAt);

    /** Takes it out of every collection. */
    void deleteByItemId(long itemId);
}
