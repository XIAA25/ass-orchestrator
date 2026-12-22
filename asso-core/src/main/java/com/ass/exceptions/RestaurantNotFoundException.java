package com.ass.exceptions;

public class RestaurantNotFoundException extends NotFoundException {
    public RestaurantNotFoundException(long id) {
        super(String.format("Restaurant with id %d not found", id));
    }
}
