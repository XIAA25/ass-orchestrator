package com.ass.entitymappers;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.entities.CurrencyTransactionEntity;
import org.springframework.stereotype.Component;

// Only written so far: the balance is a sum in the database.
@Component
public class CurrencyTransactionEntityMapper {

    public CurrencyTransactionEntity toEntity(CurrencyTransaction currencyTransaction) {
        return CurrencyTransactionEntity.builder()
                .userId(currencyTransaction.userId())
                .amount(currencyTransaction.amount())
                .reason(currencyTransaction.reason())
                .build();
    }
}
