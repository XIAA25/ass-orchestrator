package com.ass.genericrepositories;

import com.ass.domain.achievement.AchievementRule;
import java.util.List;
import java.util.Optional;

public interface AchievementRuleCoreRepository {

    /** Sorted by name, ignoring case; the levels lowest first. */
    List<AchievementRule> findAll();

    Optional<AchievementRule> findById(long id);

    /**
     * Inserts a new rule (null id) or updates an existing one. A level is recognised by its threshold: it keeps its row
     * when only its reward changes.
     */
    AchievementRule save(AchievementRule achievementRule);
}
