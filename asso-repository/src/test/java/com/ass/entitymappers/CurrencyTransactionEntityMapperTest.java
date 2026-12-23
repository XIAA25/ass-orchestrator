package com.ass.entitymappers;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.entities.CurrencyTransactionEntity;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class CurrencyTransactionEntityMapperTest {

    @InjectMocks
    private CurrencyTransactionEntityMapper currencyTransactionEntityMapper;

    @Test
    void toEntityCopiesEveryField() {
        assertThat(currencyTransactionEntityMapper.toEntity(CurrencyTransactionBuilder.builder()
                        .userId(5)
                        .amount(new BigDecimal("-100.05"))
                        .reason(CurrencyTransactionReason.ACHIEVEMENT)
                        .build()))
                .usingRecursiveComparison()
                .isEqualTo(CurrencyTransactionEntity.builder()
                        .userId(5)
                        .amount(new BigDecimal("-100.05"))
                        .reason(CurrencyTransactionReason.ACHIEVEMENT)
                        .build());
    }
}
