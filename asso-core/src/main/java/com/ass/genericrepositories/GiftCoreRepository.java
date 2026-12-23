package com.ass.genericrepositories;

import com.ass.domain.gacha.Gift;
import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface GiftCoreRepository {

    void add(Gift gift);

    /** What the player has not seen yet, newest first. */
    List<Gift> findUnseen(long userId);

    /** Marks this gift of the player and every earlier one as seen; those already seen keep their time. */
    void markSeen(long userId, long lastGiftId, Instant seenAt);

    void deleteByRarityIds(Collection<Long> rarityIds);
}
