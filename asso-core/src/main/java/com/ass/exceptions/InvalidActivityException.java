package com.ass.exceptions;

public class InvalidActivityException extends RuntimeException {
    public InvalidActivityException(String detail) {
        super(detail);
    }
}
