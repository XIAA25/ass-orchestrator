package com.ass.genericrepositories;

import java.util.Collection;
import java.util.List;
import java.util.Map;

/** The creations players did not use yet. */
public interface WaitingCreationCoreRepository {

    /** By rarity id; a rarity without any is missing. */
    Map<Long, Integer> countByRarityId(long userId);

    /** Those of all players together, by rarity id; a rarity without any is missing. */
    Map<Long, Integer> countAllByRarityId();

    /** One for each rarity id in the list, which can hold the same one more than once. */
    void add(long userId, List<Long> rarityIds);

    /** Takes one out of the player's bank; false when there is none of this rarity. */
    boolean removeOne(long userId, long rarityId);

    void deleteByRarityIds(Collection<Long> rarityIds);
}
