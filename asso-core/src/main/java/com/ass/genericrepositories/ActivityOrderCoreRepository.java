package com.ass.genericrepositories;

import java.util.List;

/** The order in which each player sees the activities. Display only: queue rules never read it. */
public interface ActivityOrderCoreRepository {

    /** The activities the player placed, in their order; empty for a player who never chose one. */
    List<Long> findActivityIdsInOrder(long userId);

    /** Replaces the player's whole order; an empty list removes it. */
    void replace(long userId, List<Long> activityIds);
}
