package com.ass.repositories;

import com.ass.genericrepositories.MetaGameCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class MetaGameRepositoryImpl implements MetaGameCoreRepository {

    // Arbitrary but fixed, and different from the queues' and the dinner's keys: they never wait for each other.
    static final long META_GAME_LOCK_KEY = 7_301_003L;

    @Autowired
    private CurrencyTransactionRepository currencyTransactionRepository;

    @Override
    public void lockMetaGame() {
        currencyTransactionRepository.lockWithAdvisoryLock(META_GAME_LOCK_KEY);
    }
}
