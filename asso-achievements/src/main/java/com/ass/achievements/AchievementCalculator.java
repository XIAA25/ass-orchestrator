package com.ass.achievements;

import com.ass.domain.achievement.AchievementLevel;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.queue.CycleTotals;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/** What a player's totals are worth: pure functions, without the database. */
final class AchievementCalculator {

    private static final int SECONDS_PER_HOUR = 3600;

    private AchievementCalculator() {}

    /** One achievement: a level, on an activity when the rule counts per activity (else null). */
    record Achievement(Long levelId, Long activityId) {}

    /**
     * What one player did, ever or in one run.
     *
     * @param plays one row per activity they have cycles on
     */
    record Totals(List<CycleTotals> plays, int firstDinnerVotes, int timesPrestiged) {}

    /** @param reward what the level pays now */
    record ReachedAchievement(Achievement achievement, int reward) {}

    /** @param activityId counts only this activity, or every one together when null */
    static long value(AchievementStatistic statistic, Long activityId, Totals totals) {
        List<CycleTotals> counted = totals.plays().stream()
                .filter(total -> activityId == null || total.activityId() == activityId)
                .toList();
        return switch (statistic) {
            case CYCLES -> counted.stream().mapToLong(CycleTotals::cycles).sum();
            // Added up before dividing: half an hour on two activities is one hour.
            case TOTAL_HOURS ->
                counted.stream().mapToLong(CycleTotals::playedSeconds).sum() / SECONDS_PER_HOUR;
            case DIFFERENT_ACTIVITIES -> counted.size();
            case FIRST_DINNER_VOTER -> totals.firstDinnerVotes();
            case TIMES_PRESTIGED -> totals.timesPrestiged();
            // Never reached, so a check never unlocks it.
            case GIVEN_BY_ADMIN -> 0;
        };
    }

    /** What the player reached of this rule and does not have yet. */
    static List<ReachedAchievement> newlyReached(
            AchievementRule achievementRule, Totals totals, Set<Achievement> alreadyUnlocked) {
        // Any activity: one total for each activity they played. Otherwise one total, of the chosen activity or all.
        List<Long> activityIds = achievementRule.scope() == AchievementScope.ANY_ACTIVITY
                ? totals.plays().stream().map(CycleTotals::activityId).toList()
                : Collections.singletonList(achievementRule.activityId());
        List<ReachedAchievement> reached = new ArrayList<>();
        for (Long activityId : activityIds) {
            long value = value(achievementRule.statistic(), activityId, totals);
            for (AchievementLevel level : achievementRule.levels()) {
                Achievement achievement = new Achievement(level.id(), activityId);
                if (value >= level.threshold() && !alreadyUnlocked.contains(achievement)) {
                    reached.add(new ReachedAchievement(achievement, level.reward()));
                }
            }
        }
        return reached;
    }
}
