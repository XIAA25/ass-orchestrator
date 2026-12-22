package com.ass.genericrepositories;

import com.ass.domain.achievement.AchievementRule;
import java.util.List;

public interface AchievementRuleCoreRepository {

    /**
     * Makes this transaction the only one changing anything about the meta-game until it ends. Must be the first
     * database call of every change.
     */
    void lockMetaGame();

    /** Sorted by name, ignoring case; the levels lowest first. */
    List<AchievementRule> findAll();

    /**
     * Inserts a new rule (null id) or updates an existing one. A level is recognised by its threshold: it keeps its row
     * when only its reward changes.
     */
    AchievementRule save(AchievementRule achievementRule);
}
