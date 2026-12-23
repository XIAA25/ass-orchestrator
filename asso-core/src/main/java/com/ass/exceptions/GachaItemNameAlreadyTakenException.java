package com.ass.exceptions;

public class GachaItemNameAlreadyTakenException extends RuntimeException {
    public GachaItemNameAlreadyTakenException(String name) {
        super(String.format("An item named '%s' already exists", name));
    }
}
