package com.ass.exceptions;

public class MetaGameOffException extends RuntimeException {
    public MetaGameOffException() {
        super("The meta-game is off. Turn it on first");
    }
}
