package com.ass.exceptions;

public class InvalidQueueSettingsException extends RuntimeException {
    public InvalidQueueSettingsException(String detail) {
        super(detail);
    }
}
