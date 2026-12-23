package com.ass.exceptions;

public class NoCreationWaitingException extends RuntimeException {
    public NoCreationWaitingException() {
        super("You have no creation of this rarity waiting");
    }
}
