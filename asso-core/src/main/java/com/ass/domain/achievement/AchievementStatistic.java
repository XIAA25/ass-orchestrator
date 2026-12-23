package com.ass.domain.achievement;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a rule counts (achievements spec A-D1). A new kind needs code. */
@Getter
@RequiredArgsConstructor
public enum AchievementStatistic {
    /** Plays that counted. */
    CYCLES(true, true),
    /** Whole hours of plays that counted. */
    TOTAL_HOURS(true, true),
    /** How many activities have at least one play that counted. */
    DIFFERENT_ACTIVITIES(false, true),
    /** Dinner polls in which they voted before anybody else. */
    FIRST_DINNER_VOTER(false, true),
    /** Always permanent: in a run it would always be zero. */
    TIMES_PRESTIGED(false, false),
    /** Counts nothing: an admin gives it to a player by hand. Always permanent, with one level that reaches 1. */
    GIVEN_BY_ADMIN(false, false);

    /** Whether the rule must say on which activities it counts. */
    private final boolean scoped;

    /** Whether a rule may count it per run. */
    private final boolean resettable;
}
