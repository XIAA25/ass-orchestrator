package com.ass.genericrepositories;

import com.ass.domain.currency.CurrencyTransaction;
import java.math.BigDecimal;
import java.util.List;

public interface CurrencyCoreRepository {

    void saveAll(List<CurrencyTransaction> currencyTransactions);

    /** The sum of the user's transactions; 0 without any. */
    BigDecimal sumAmounts(long userId);
}
