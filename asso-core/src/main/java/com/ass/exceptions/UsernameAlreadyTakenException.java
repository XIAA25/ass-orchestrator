package com.ass.exceptions;

public class UsernameAlreadyTakenException extends RuntimeException {
    public UsernameAlreadyTakenException(String username) {
        super(String.format("Username '%s' is already taken", username));
    }
}
