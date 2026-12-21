package com.ass.exceptions;

public class ActivityNotFoundException extends NotFoundException {
    public ActivityNotFoundException(long id) {
        super(String.format("Activity with id %d not found", id));
    }
}
