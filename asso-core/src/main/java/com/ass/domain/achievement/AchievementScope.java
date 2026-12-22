package com.ass.domain.achievement;

/** On which activities a rule counts. */
public enum AchievementScope {
    ONE_ACTIVITY,
    /** Each activity separately: every one has its own total. */
    ANY_ACTIVITY,
    /** One total over all of them. */
    ALL_ACTIVITIES
}
