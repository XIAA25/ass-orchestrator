package com.ass.repositories;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.entitymappers.CurrencyTransactionEntityMapper;
import com.ass.genericrepositories.CurrencyCoreRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class CurrencyRepositoryImpl implements CurrencyCoreRepository {

    @Autowired
    private CurrencyTransactionRepository currencyTransactionRepository;

    @Autowired
    private CurrencyTransactionEntityMapper currencyTransactionEntityMapper;

    @Override
    public void saveAll(List<CurrencyTransaction> currencyTransactions) {
        currencyTransactionRepository.saveAll(currencyTransactions.stream()
                .map(currencyTransactionEntityMapper::toEntity)
                .toList());
    }

    @Override
    public BigDecimal sumAmounts(long userId) {
        return currencyTransactionRepository.sumAmounts(userId);
    }
}
