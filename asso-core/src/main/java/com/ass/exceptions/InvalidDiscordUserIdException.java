package com.ass.exceptions;

public class InvalidDiscordUserIdException extends RuntimeException {
    public InvalidDiscordUserIdException() {
        super("A Discord user ID is a number of 15 to 25 digits, not a username");
    }
}
