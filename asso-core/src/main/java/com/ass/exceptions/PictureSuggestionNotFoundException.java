package com.ass.exceptions;

public class PictureSuggestionNotFoundException extends NotFoundException {
    public PictureSuggestionNotFoundException(String id) {
        super(String.format("Suggested picture %s is not available", id));
    }
}
