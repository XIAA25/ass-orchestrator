package com.ass.exceptions;

public class InvalidActivityOrderException extends RuntimeException {
    public InvalidActivityOrderException(String detail) {
        super(detail);
    }
}
