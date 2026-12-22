package com.ass.genericrepositories;

import com.ass.domain.achievement.Prestige;
import java.util.Collection;
import java.util.List;

public interface PrestigeCoreRepository {

    /** Every prestige of these players, oldest first. */
    List<Prestige> findByUserIds(Collection<Long> userIds);

    void save(Prestige prestige);
}
