package com.ass.exceptions;

public class InvalidCoinGiftException extends RuntimeException {
    public InvalidCoinGiftException(String detail) {
        super(detail);
    }
}
