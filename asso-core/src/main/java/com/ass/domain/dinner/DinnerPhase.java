package com.ass.domain.dinner;

/** Always in this order; a poll nobody voted in skips ordering. */
public enum DinnerPhase {
    VOTING,
    ORDERING,
    CLOSED
}
