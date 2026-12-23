package com.ass.services;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.genericrepositories.CurrencyCoreRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The players' currency: a list of transactions, whose sum is the balance (achievements spec, A-D8). */
@Service
public class CurrencyService {

    @Autowired
    private CurrencyCoreRepository currencyCoreRepository;

    /** In the caller's transaction, which also stores why it pays. */
    @Transactional
    public void pay(List<CurrencyTransaction> currencyTransactions) {
        currencyCoreRepository.saveAll(currencyTransactions);
    }

    public BigDecimal getBalance(long userId) {
        return currencyCoreRepository.sumAmounts(userId);
    }
}
