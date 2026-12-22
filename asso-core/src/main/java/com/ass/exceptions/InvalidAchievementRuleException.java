package com.ass.exceptions;

/** An achievement rule that breaks a limit or does not make sense; the message says why. */
public class InvalidAchievementRuleException extends RuntimeException {
    public InvalidAchievementRuleException(String message) {
        super(message);
    }
}
