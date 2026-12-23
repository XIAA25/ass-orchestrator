package com.ass.achievements;

import static org.assertj.core.api.Assertions.assertThat;

import com.ass.achievements.AchievementCalculator.Achievement;
import com.ass.achievements.AchievementCalculator.ReachedAchievement;
import com.ass.achievements.AchievementCalculator.Totals;
import com.ass.domain.achievement.AchievementLevelBuilder;
import com.ass.domain.achievement.AchievementRule;
import com.ass.domain.achievement.AchievementRuleBuilder;
import com.ass.domain.achievement.AchievementScope;
import com.ass.domain.achievement.AchievementStatistic;
import com.ass.domain.queue.CycleTotals;
import com.ass.domain.queue.CycleTotalsBuilder;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class AchievementCalculatorTest {

    private static final long MAIMAI = 1;
    private static final long CHUNITHM = 2;
    private static final long FIRST_LEVEL = 11;
    private static final long THIRD_LEVEL = 13;

    // 3 cycles and 1.5 hours of maimai, 1 cycle and half an hour of CHUNITHM.
    private static final Totals TOTALS = new Totals(List.of(plays(MAIMAI, 3, 5400), plays(CHUNITHM, 1, 1800)), 4, 2);

    @Test
    void cyclesAreCountedOnOneActivityOrTogether() {
        assertThat(AchievementCalculator.value(AchievementStatistic.CYCLES, MAIMAI, TOTALS))
                .isEqualTo(3);
        assertThat(AchievementCalculator.value(AchievementStatistic.CYCLES, null, TOTALS))
                .isEqualTo(4);
        assertThat(AchievementCalculator.value(AchievementStatistic.CYCLES, 99L, TOTALS))
                .isZero();
    }

    @Test
    void hoursAreWholeAndAddedUpBeforeRoundingDown() {
        assertThat(AchievementCalculator.value(AchievementStatistic.TOTAL_HOURS, MAIMAI, TOTALS))
                .isEqualTo(1);
        assertThat(AchievementCalculator.value(AchievementStatistic.TOTAL_HOURS, CHUNITHM, TOTALS))
                .isZero();
        assertThat(AchievementCalculator.value(AchievementStatistic.TOTAL_HOURS, null, TOTALS))
                .isEqualTo(2);
    }

    @Test
    void differentActivitiesAreThoseWithACycle() {
        assertThat(AchievementCalculator.value(AchievementStatistic.DIFFERENT_ACTIVITIES, null, TOTALS))
                .isEqualTo(2);
        assertThat(AchievementCalculator.value(
                        AchievementStatistic.DIFFERENT_ACTIVITIES, null, new Totals(List.of(), 0, 0)))
                .isZero();
    }

    @Test
    void timesPrestigedIsNotAboutPlays() {
        assertThat(AchievementCalculator.value(AchievementStatistic.TIMES_PRESTIGED, null, TOTALS))
                .isEqualTo(2);
    }

    @Test
    void firstDinnerVotesAreNotAboutPlays() {
        assertThat(AchievementCalculator.value(AchievementStatistic.FIRST_DINNER_VOTER, null, TOTALS))
                .isEqualTo(4);
    }

    @Test
    void whatTheAdminGivesIsNeverReached() {
        assertThat(AchievementCalculator.value(AchievementStatistic.GIVEN_BY_ADMIN, null, TOTALS))
                .isZero();
    }

    @Test
    void anyActivityUnlocksTheLevelsOnEachActivitySeparately() {
        assertThat(AchievementCalculator.newlyReached(rule(AchievementScope.ANY_ACTIVITY, null), TOTALS, Set.of()))
                .containsExactly(
                        reached(FIRST_LEVEL, MAIMAI, 100),
                        reached(THIRD_LEVEL, MAIMAI, 300),
                        reached(FIRST_LEVEL, CHUNITHM, 100));
    }

    @Test
    void allActivitiesUnlocksEachLevelOnce() {
        assertThat(AchievementCalculator.newlyReached(rule(AchievementScope.ALL_ACTIVITIES, null), TOTALS, Set.of()))
                .containsExactly(reached(FIRST_LEVEL, null, 100), reached(THIRD_LEVEL, null, 300));
    }

    @Test
    void oneActivityIgnoresTheOthers() {
        assertThat(AchievementCalculator.newlyReached(rule(AchievementScope.ONE_ACTIVITY, CHUNITHM), TOTALS, Set.of()))
                .containsExactly(reached(FIRST_LEVEL, CHUNITHM, 100));
    }

    @Test
    void whatThePlayerHasIsNotReachedAgain() {
        Set<Achievement> unlocked =
                Set.of(new Achievement(FIRST_LEVEL, MAIMAI), new Achievement(FIRST_LEVEL, CHUNITHM));

        assertThat(AchievementCalculator.newlyReached(rule(AchievementScope.ANY_ACTIVITY, null), TOTALS, unlocked))
                .containsExactly(reached(THIRD_LEVEL, MAIMAI, 300));
    }

    private static CycleTotals plays(long activityId, int cycles, long playedSeconds) {
        return CycleTotalsBuilder.builder()
                .userId(5)
                .activityId(activityId)
                .cycles(cycles)
                .playedSeconds(playedSeconds)
                .build();
    }

    /** Cycles reach 1 / 3 / 10. */
    private static AchievementRule rule(AchievementScope scope, Long activityId) {
        return AchievementRuleBuilder.builder()
                .id(4L)
                .name("Regular")
                .statistic(AchievementStatistic.CYCLES)
                .scope(scope)
                .activityId(activityId)
                .levels(List.of(
                        AchievementLevelBuilder.builder()
                                .id(FIRST_LEVEL)
                                .threshold(1)
                                .reward(100)
                                .build(),
                        AchievementLevelBuilder.builder()
                                .id(THIRD_LEVEL)
                                .threshold(3)
                                .reward(300)
                                .build(),
                        AchievementLevelBuilder.builder()
                                .id(20L)
                                .threshold(10)
                                .reward(1000)
                                .build()))
                .enabled(true)
                .build();
    }

    private static ReachedAchievement reached(long levelId, Long activityId, int reward) {
        return new ReachedAchievement(new Achievement(levelId, activityId), reward);
    }
}
