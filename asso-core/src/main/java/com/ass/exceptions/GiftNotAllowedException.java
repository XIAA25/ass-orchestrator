package com.ass.exceptions;

/** The player can't be given anything: they are banned or have the meta-game off. */
public class GiftNotAllowedException extends RuntimeException {
    public GiftNotAllowedException(String username) {
        super(String.format("%s is banned or has the meta-game off", username));
    }
}
