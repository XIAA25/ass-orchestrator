package com.ass.exceptions;

public class InvalidTokenException extends RuntimeException {
    public InvalidTokenException() {
        super("Missing or invalid authentication token");
    }
}
