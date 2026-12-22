package com.ass.exceptions;

/** An admin owns the installation: banning one could leave nobody able to lift the ban. */
public class AdminNotBannableException extends RuntimeException {
    public AdminNotBannableException() {
        super("An admin can't be banned");
    }
}
