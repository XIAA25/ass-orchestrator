package com.ass.exceptions;

/** An achievement that can't be given by hand, or not to this player; the message says why. */
public class AchievementNotGivableException extends RuntimeException {
    public AchievementNotGivableException(String message) {
        super(message);
    }
}
