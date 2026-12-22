package com.ass.domain.currency;

import io.soabase.recordbuilder.core.RecordBuilder;

/** One change to a player's currency. */
@RecordBuilder
public record CurrencyTransaction(long userId, int amount, CurrencyTransactionReason reason) {}
