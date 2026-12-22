package com.ass.exceptions;

/** Same exception for an unknown username and a wrong, used or expired code: callers learn nothing about accounts. */
public class InvalidPasswordResetCodeException extends RuntimeException {
    public InvalidPasswordResetCodeException() {
        super("The username or the code is not right, or the code has expired. Ask the admin for a new one");
    }
}
