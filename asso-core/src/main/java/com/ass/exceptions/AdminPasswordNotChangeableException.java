package com.ass.exceptions;

/** An admin's password comes from the installation's configuration (ADR-006, First admin), not from the app. */
public class AdminPasswordNotChangeableException extends RuntimeException {
    public AdminPasswordNotChangeableException() {
        super("An admin's password can't be changed in the app: it is the one in the .env file");
    }
}
