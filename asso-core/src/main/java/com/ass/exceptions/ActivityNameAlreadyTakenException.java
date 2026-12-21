package com.ass.exceptions;

public class ActivityNameAlreadyTakenException extends RuntimeException {
    public ActivityNameAlreadyTakenException(String name) {
        super(String.format("An activity named '%s' already exists", name));
    }
}
