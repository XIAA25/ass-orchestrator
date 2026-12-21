package com.ass.exceptions;

/** Base class of every "this thing does not exist" exception; the REST layer maps it to 404. */
public abstract class NotFoundException extends RuntimeException {
    protected NotFoundException(String message) {
        super(message);
    }
}
