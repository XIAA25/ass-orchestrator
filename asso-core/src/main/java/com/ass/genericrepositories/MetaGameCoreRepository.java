package com.ass.genericrepositories;

public interface MetaGameCoreRepository {

    /**
     * Makes this transaction the only one changing anything about the meta-game (achievements, currency) until it ends.
     * Must be the first database call of every change.
     */
    void lockMetaGame();
}
