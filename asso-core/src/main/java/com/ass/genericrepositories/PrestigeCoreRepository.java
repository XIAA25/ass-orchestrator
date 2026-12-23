package com.ass.genericrepositories;

import com.ass.domain.achievement.Prestige;
import java.util.Collection;
import java.util.List;
import java.util.Map;

public interface PrestigeCoreRepository {

    /** Every prestige of these players, oldest first. */
    List<Prestige> findByUserIds(Collection<Long> userIds);

    /** How many times each player prestiged, by user id; players who never did are left out. */
    Map<Long, Integer> countPerPlayer();

    void save(Prestige prestige);
}
