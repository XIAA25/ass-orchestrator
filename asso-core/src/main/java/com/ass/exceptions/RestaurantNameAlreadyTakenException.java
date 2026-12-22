package com.ass.exceptions;

public class RestaurantNameAlreadyTakenException extends RuntimeException {
    public RestaurantNameAlreadyTakenException(String name) {
        super(String.format("A restaurant named '%s' already exists", name));
    }
}
