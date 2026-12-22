package com.ass.exceptions;

/** Valid in itself, but not in the dinner poll's current phase. */
public class DinnerActionNotAllowedException extends RuntimeException {
    public DinnerActionNotAllowedException(String message) {
        super(message);
    }
}
