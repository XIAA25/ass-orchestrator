package com.ass.exceptions;

public class WrongCurrentPasswordException extends RuntimeException {
    public WrongCurrentPasswordException() {
        super("Your current password is not right");
    }
}
