package com.ass.domain.queue;

import io.soabase.recordbuilder.core.RecordBuilder;

/**
 * The queue's admin settings (settings spec S-D5). A change applies from the next turn offer, cooldown or join:
 * deadlines already set stay as they are.
 *
 * @param turnOfferSeconds time to accept a turn offer
 * @param crossActivityTurnOfferSeconds time to accept an offer while playing on another activity (shorter: the
 *     player stands at that other activity, and the others waiting should not lose the full time)
 * @param courtesyCooldownSeconds after finishing or switching away with nobody waiting, how long before the player
 *     can rejoin that activity; 0 switches the cooldown off
 * @param maxCatchUpCycles the fair queue's maximum catch-up (K): a player joining further behind the activity's
 *     pace has the rest forgiven (counted as played); 0 switches catching up off
 * @param coinsPerCycle what a counted cycle pays on an activity without its own amount
 */
@RecordBuilder
public record QueueSettings(
        int turnOfferSeconds,
        int crossActivityTurnOfferSeconds,
        int courtesyCooldownSeconds,
        int maxCatchUpCycles,
        int coinsPerCycle) {}
