package com.ass.repositories;

import com.ass.entities.FreePullEntity;
import com.ass.genericrepositories.FreePullCoreRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class FreePullRepositoryImpl implements FreePullCoreRepository {

    @Autowired
    private FreePullRepository freePullRepository;

    @Override
    public int count(long userId) {
        return Math.toIntExact(freePullRepository.sumAmounts(userId));
    }

    @Override
    public void add(long userId, int amount) {
        freePullRepository.save(
                FreePullEntity.builder().userId(userId).amount(amount).build());
    }
}
