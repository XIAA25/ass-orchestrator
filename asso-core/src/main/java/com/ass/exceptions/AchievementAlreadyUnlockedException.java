package com.ass.exceptions;

/** A change that would alter an achievement somebody already has; the message says which part is fixed. */
public class AchievementAlreadyUnlockedException extends RuntimeException {
    public AchievementAlreadyUnlockedException(String message) {
        super(message);
    }
}
