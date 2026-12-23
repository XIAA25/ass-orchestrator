package com.ass.genericrepositories;

public interface FreePullCoreRepository {

    /** How many the player has left. */
    int count(long userId);

    /** @param amount negative for free pulls that were used */
    void add(long userId, int amount);
}
