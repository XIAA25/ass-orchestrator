package com.ass.domain.currency;

import io.soabase.recordbuilder.core.RecordBuilder;
import java.math.BigDecimal;

/** One change to a player's currency. Only a duplicate can pay hundredths, by the prestige bonus. */
@RecordBuilder
public record CurrencyTransaction(long userId, BigDecimal amount, CurrencyTransactionReason reason) {}
