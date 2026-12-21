package com.ass.exceptions;

public class InvalidImageException extends RuntimeException {
    public InvalidImageException(String detail) {
        super(detail);
    }
}
