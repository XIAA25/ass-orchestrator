package com.ass.facades;

import com.ass.domain.achievement.AchievementRule;
import java.util.List;

/** The achievements (achievements spec). */
public interface AchievementFacade {

    /** On or off, sorted by name. */
    List<AchievementRule> listRules();

    AchievementRule createRule(AchievementRule achievementRule);

    /** Replaces every field, on/off and the levels included. */
    AchievementRule updateRule(AchievementRule achievementRule);
}
