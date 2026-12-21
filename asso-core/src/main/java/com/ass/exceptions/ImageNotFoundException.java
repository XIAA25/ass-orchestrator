package com.ass.exceptions;

public class ImageNotFoundException extends NotFoundException {
    public ImageNotFoundException(long id) {
        super(String.format("Image with id %d not found", id));
    }
}
