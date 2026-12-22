package com.ass.domain.achievement;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

/** What a rule counts (achievements spec A-D1). A new kind needs code. */
@Getter
@RequiredArgsConstructor
public enum AchievementStatistic {
    /** Plays that counted. */
    CYCLES(true),
    /** Whole hours of plays that counted. */
    TOTAL_HOURS(true),
    /** How many activities have at least one play that counted. */
    DIFFERENT_ACTIVITIES(false);

    /** Whether the rule must say on which activities it counts. */
    private final boolean scoped;
}
