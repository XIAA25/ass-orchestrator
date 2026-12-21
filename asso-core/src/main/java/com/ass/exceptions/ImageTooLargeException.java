package com.ass.exceptions;

public class ImageTooLargeException extends RuntimeException {
    public ImageTooLargeException(String detail) {
        super(detail);
    }
}
