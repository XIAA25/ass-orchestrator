package com.ass.facades;

import com.ass.domain.achievement.AchievementPreview;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleOverview;
import com.ass.domain.achievement.AchievementSettings;
import com.ass.domain.achievement.AchievementSettingsOverview;
import com.ass.domain.achievement.PlayerAchievements;
import com.ass.domain.achievement.PlayerProfile;
import com.ass.domain.achievement.UnseenUnlock;
import com.ass.domain.leaderboard.LeaderboardEntry;
import com.ass.domain.user.User;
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
     * Who can still be given this achievement, sorted by username: players with the meta-game who don't have it and are
     * not banned. Throws {@link com.ass.exceptions.AchievementNotGivableException} for one that is off, or that players
     * unlock themselves.
     */
    List<User> listCandidates(long ruleId);

    /** Gives it to one of the {@link #listCandidates} and pays them; anyone else is refused. It can't be undone. */
    void giveAchievement(long ruleId, long userId);

    /**
     * Unlocks and pays what these players reached and do not have yet, leaving out those without the meta-game. Doing it
     * again changes nothing.
     */
    void checkPlayers(Collection<Long> userIds);

    /** Throws {@link com.ass.exceptions.MetaGameOffException} for a player without the meta-game. */
    PlayerAchievements getAchievements(long userId);

    /** What the player unlocked and has not closed the notice of, newest first. Refused like {@link #getAchievements}. */
    List<UnseenUnlock> listUnseenUnlocks(long userId);

    /** The player closed the notice: this unlock of theirs and every earlier one are seen. Doing it again changes nothing. */
    void markUnlocksSeen(long userId, long lastUnlockId);

    /**
     * Everyone with a permanent achievement, the most first, and equal numbers by who got there first. Without banned
     * players and players without the meta-game; refused for a viewer without it, like {@link #getAchievements}.
     */
    List<LeaderboardEntry> getAchievementLeaderboard(long viewerId);

    /** The same by number of prestiges. */
    List<LeaderboardEntry> getPrestigeLeaderboard(long viewerId);

    /**
     * What a player has, as the viewer may see it: the secret achievements the viewer does not have are only counted.
     * Throws {@link com.ass.exceptions.UserNotFoundException} for a player who can't be on the leaderboard.
     */
    PlayerProfile getPlayer(long viewerId, long playerId);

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
