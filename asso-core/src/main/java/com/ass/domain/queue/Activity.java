package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * Something people queue for (glossary: activity).
 *
 * @param capacity how many players take part at the same time
 * @param minimumCycleSeconds how long a turn must last before it counts as a cycle; 0 counts it immediately
 * @param coinsPerCycle what a counted cycle pays; null pays the default from the settings
 * @param enabled "on": visible to players. Activities are never deleted, only switched off.
 */
@RecordBuilder
public record Activity(
        Long id, String name, int capacity, int minimumCycleSeconds, Integer coinsPerCycle, boolean enabled) {

    /** What a counted cycle pays: its own amount, or the default from the settings. */
    public int coinsPerCycleOr(int defaultCoins) {
        return coinsPerCycle == null ? defaultCoins : coinsPerCycle;
    }
}
