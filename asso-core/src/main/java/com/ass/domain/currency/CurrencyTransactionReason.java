package com.ass.domain.currency;

/** Why a player's currency changed. */
public enum CurrencyTransactionReason {
    ACHIEVEMENT,
    PRESTIGE,
    CYCLE,
    /** Given by an admin. */
    GIFT
}
