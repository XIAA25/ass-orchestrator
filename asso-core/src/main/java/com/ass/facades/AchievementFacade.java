package com.ass.facades;

import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsOverview;
import com.ass.domain.achievement.PlayerAchievements;
import java.util.Collection;
import java.util.List;

/** The achievements (achievements spec). */
public interface AchievementFacade {

    /** On or off, sorted by name. */
    List<AchievementRuleOverview> listRules();

    /** Also unlocks it at once for everyone who already reached it, and pays them. */
    AchievementRuleOverview createRule(AchievementRule achievementRule);

    /**
     * Replaces every field, on/off and the levels included, and unlocks like {@link #createRule}. Once somebody has one of
     * its levels, what it counts and the levels they have can no longer change.
     */
    AchievementRuleOverview updateRule(AchievementRule achievementRule);

    /** What creating (null id) or updating the rule would unlock. Changes nothing; refuses what saving would refuse. */
    AchievementPreview previewRule(AchievementRule achievementRule);

    /**
     * Unlocks and pays what these players reached and do not have yet, leaving out those without the meta-game. Doing it
     * again changes nothing.
     */
    void checkPlayers(Collection<Long> userIds);

    /** Throws {@link com.ass.exceptions.MetaGameOffException} for a player without the meta-game. */
    PlayerAchievements getAchievements(long userId);

    /**
     * Pays the prestige reward and starts the player's next run, which resets their repeatable achievements. Unlocks and
     * pays first what they reached in the run that ends. Throws
     * {@link com.ass.exceptions.PrestigeNotAvailableException} before the threshold of the settings.
     */
    PlayerAchievements prestige(long userId);

    AchievementSettingsOverview getSettings();

    /** Applies at once, also to runs that already started. */
    AchievementSettingsOverview updateSettings(AchievementSettings achievementSettings);
}
