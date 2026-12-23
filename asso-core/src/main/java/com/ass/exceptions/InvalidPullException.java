package com.ass.exceptions;

public class InvalidPullException extends RuntimeException {
    public InvalidPullException(int maximum) {
        super(String.format("You can pull 1 to %d times at once", maximum));
    }
}
