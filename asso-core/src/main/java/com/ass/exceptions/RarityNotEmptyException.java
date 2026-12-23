package com.ass.exceptions;

public class RarityNotEmptyException extends RuntimeException {
    public RarityNotEmptyException(String name, int items) {
        super(String.format(
                "%s still has %d %s first",
                name, items, items == 1 ? "item. Move or delete it" : "items. Move or delete them"));
    }
}
