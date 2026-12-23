package com.ass.exceptions;

public class InvalidGachaItemException extends RuntimeException {
    public InvalidGachaItemException(String detail) {
        super(detail);
    }
}
