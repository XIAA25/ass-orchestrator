package com.ass.exceptions;

/** Same exception for an unknown username and a wrong password, so callers cannot tell which usernames exist. */
public class InvalidCredentialsException extends RuntimeException {
    public InvalidCredentialsException() {
        super("Invalid username or password");
    }
}
