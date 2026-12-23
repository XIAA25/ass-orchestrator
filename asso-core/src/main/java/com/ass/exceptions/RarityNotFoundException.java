package com.ass.exceptions;

public class RarityNotFoundException extends NotFoundException {
    public RarityNotFoundException(long id) {
        super(String.format("Rarity with id %d not found", id));
    }
}
