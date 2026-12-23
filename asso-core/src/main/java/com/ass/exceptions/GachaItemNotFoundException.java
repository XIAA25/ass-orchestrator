package com.ass.exceptions;

public class GachaItemNotFoundException extends NotFoundException {
    public GachaItemNotFoundException(long id) {
        super(String.format("Item with id %d not found", id));
    }
}
