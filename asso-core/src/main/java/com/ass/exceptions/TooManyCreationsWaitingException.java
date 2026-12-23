package com.ass.exceptions;

public class TooManyCreationsWaitingException extends RuntimeException {
    public TooManyCreationsWaitingException(int waiting, int maximum) {
        super(String.format(
                "You have %d creations waiting. You can pull again when you have fewer than %d", waiting, maximum));
    }
}
