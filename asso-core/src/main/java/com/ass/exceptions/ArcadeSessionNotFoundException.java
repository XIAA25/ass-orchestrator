package com.ass.exceptions;

public class ArcadeSessionNotFoundException extends NotFoundException {
    public ArcadeSessionNotFoundException(long id) {
        super(String.format("Session with id %d not found", id));
    }

    private ArcadeSessionNotFoundException(String message) {
        super(message);
    }

    public static ArcadeSessionNotFoundException noneRunning() {
        return new ArcadeSessionNotFoundException("No session is running");
    }
}
