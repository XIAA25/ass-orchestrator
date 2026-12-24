package com.ass.exceptions;

/** The backup could not be made. Answered as a 500: the reason is for the server log, not for the screen. */
public class DatabaseExportException extends RuntimeException {
    public DatabaseExportException(String detail) {
        super(detail);
    }

    public DatabaseExportException(String detail, Throwable cause) {
        super(detail, cause);
    }
}
