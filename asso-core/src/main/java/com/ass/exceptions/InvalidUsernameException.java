package com.ass.exceptions;

public class InvalidUsernameException extends RuntimeException {
    public InvalidUsernameException() {
        super("Username must be 3 to 32 characters long and contain only letters, digits, '_', '-' or '.'");
    }
}
