package com.ass.exceptions;

public class CannotAffordPullsException extends RuntimeException {
    public CannotAffordPullsException(long affordable) {
        super(
                affordable == 0
                        ? "You can't afford a pull now"
                        : String.format("You can afford %d %s now", affordable, affordable == 1 ? "pull" : "pulls"));
    }
}
