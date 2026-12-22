package com.ass.achievements;

import com.ass.achievements.AchievementCalculator.Totals;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementUnlock;
import java.util.List;

/**
 * Where a player is now.
 *
 * @param allTime what permanent achievements count
 * @param thisRun what repeatable achievements count: since their last prestige, or ever without one
 * @param unlocks what they have now: the permanent achievements, and the repeatable ones of this run
 */
record PlayerStanding(int timesPrestiged, Totals allTime, Totals thisRun, List<AchievementUnlock> unlocks) {

    Totals totalsFor(AchievementRule achievementRule) {
        return achievementRule.resetsAfterPrestige() ? thisRun : allTime;
    }

    /** What an unlock of this rule stores as its run. */
    Integer runFor(AchievementRule achievementRule) {
        return achievementRule.resetsAfterPrestige() ? timesPrestiged : null;
    }

    int unlocksThisRun() {
        return (int) unlocks.stream().filter(unlock -> unlock.run() != null).count();
    }
}
