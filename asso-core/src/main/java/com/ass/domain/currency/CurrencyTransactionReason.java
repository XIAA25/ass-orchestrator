package com.ass.domain.currency;

/** Why a player's currency changed. */
public enum CurrencyTransactionReason {
    ACHIEVEMENT,
    PRESTIGE,
    CYCLE,
    /** Given by an admin. */
    GIFT,
    /** What pulling costs: the only negative one. */
    PULL,
    /** Items the player already had, sold. */
    DUPLICATE
}
