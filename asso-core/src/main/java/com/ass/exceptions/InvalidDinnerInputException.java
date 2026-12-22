package com.ass.exceptions;

/** A vote, order, restaurant or dinner setting that breaks a rule; the message says which. */
public class InvalidDinnerInputException extends RuntimeException {
    public InvalidDinnerInputException(String message) {
        super(message);
    }
}
