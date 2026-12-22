package com.ass.entitymappers;

import com.ass.domain.dinner.Restaurant;
import com.ass.domain.dinner.RestaurantBuilder;
import com.ass.entities.RestaurantEntity;
import org.springframework.stereotype.Component;

@Component
public class RestaurantEntityMapper {

    public Restaurant toDomain(RestaurantEntity restaurantEntity) {
        return RestaurantBuilder.builder()
                .id(restaurantEntity.getId())
                .name(restaurantEntity.getName())
                .mapsUrl(restaurantEntity.getMapsUrl())
                .enabled(restaurantEntity.isEnabled())
                .build();
    }

    /** Copies every field onto a new or loaded row, keeping its id and timestamps. */
    public void copyToEntity(Restaurant restaurant, RestaurantEntity restaurantEntity) {
        restaurantEntity.setName(restaurant.name());
        restaurantEntity.setMapsUrl(restaurant.mapsUrl());
        restaurantEntity.setEnabled(restaurant.enabled());
    }
}
