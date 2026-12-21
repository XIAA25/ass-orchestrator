package com.ass.exceptions;

public class InvalidPasswordException extends RuntimeException {
    public InvalidPasswordException() {
        super("Password must be at least 8 characters and at most 72 bytes long");
    }
}
