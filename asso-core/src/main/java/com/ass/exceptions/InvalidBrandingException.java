package com.ass.exceptions;

public class InvalidBrandingException extends RuntimeException {
    public InvalidBrandingException(String detail) {
        super(detail);
    }
}
