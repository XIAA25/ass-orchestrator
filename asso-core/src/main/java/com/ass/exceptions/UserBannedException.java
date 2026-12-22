package com.ass.exceptions;

public class UserBannedException extends RuntimeException {
    public UserBannedException() {
        super("This account is banned");
    }
}
