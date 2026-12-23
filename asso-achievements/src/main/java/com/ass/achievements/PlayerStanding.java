package com.ass.achievements;

import com.ass.achievements.AchievementCalculator.Totals;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementUnlock;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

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

    /** What they have of this level, on this activity when it counts per activity (else null). */
    Optional<AchievementUnlock> unlockOf(Long levelId, Long activityId) {
        return unlocks.stream()
                .filter(unlock -> unlock.levelId().equals(levelId) && Objects.equals(unlock.activityId(), activityId))
                .findFirst();
    }

    int unlocksThisRun() {
        return (int) unlocks.stream().filter(unlock -> unlock.run() != null).count();
    }
}
