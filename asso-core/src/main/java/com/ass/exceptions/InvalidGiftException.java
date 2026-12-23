package com.ass.exceptions;

public class InvalidGiftException extends RuntimeException {
    public InvalidGiftException(String detail) {
        super(detail);
    }
}
