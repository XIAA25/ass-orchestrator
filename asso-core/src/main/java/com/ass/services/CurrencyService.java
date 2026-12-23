package com.ass.services;

import com.ass.domain.currency.CurrencyTransaction;
import com.ass.domain.currency.CurrencyTransactionBuilder;
import com.ass.domain.currency.CurrencyTransactionReason;
import com.ass.domain.user.User;
import com.ass.exceptions.GiftNotAllowedException;
import com.ass.exceptions.InvalidCoinGiftException;
import com.ass.exceptions.UserNotFoundException;
import com.ass.genericrepositories.CurrencyCoreRepository;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** The players' currency: a list of transactions, whose sum is the balance (achievements spec, A-D8). */
@Service
public class CurrencyService {

    static final int GIFT_MAX = 1_000_000;

    @Autowired
    private CurrencyCoreRepository currencyCoreRepository;

    @Autowired
    private UserService userService;

    /** In the caller's transaction, which also stores why it pays. */
    @Transactional
    public void pay(List<CurrencyTransaction> currencyTransactions) {
        currencyCoreRepository.saveAll(currencyTransactions);
    }

    /** From an admin to a player who takes part in the meta-game. It can't be taken back. */
    @Transactional
    public void give(long userId, int amount) {
        if (amount < 1 || amount > GIFT_MAX) {
            throw new InvalidCoinGiftException(String.format("The amount must be between 1 and %d", GIFT_MAX));
        }
        User user = userService.findById(userId).orElseThrow(() -> new UserNotFoundException(userId));
        if (!user.metaGameOptIn() || user.isBanned()) {
            throw new GiftNotAllowedException(user.username());
        }
        pay(List.of(CurrencyTransactionBuilder.builder()
                .userId(userId)
                .amount(amount)
                .reason(CurrencyTransactionReason.GIFT)
                .build()));
    }

    public long getBalance(long userId) {
        return currencyCoreRepository.sumAmounts(userId);
    }
}
