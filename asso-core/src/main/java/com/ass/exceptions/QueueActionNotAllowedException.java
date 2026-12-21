package com.ass.exceptions;

/** A queue action that the player's current state does not allow, e.g. accepting without a turn offer. */
public class QueueActionNotAllowedException extends RuntimeException {
    public QueueActionNotAllowedException(String detail) {
        super(detail);
    }
}
