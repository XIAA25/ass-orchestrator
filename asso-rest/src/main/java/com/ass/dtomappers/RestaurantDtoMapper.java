package com.ass.dtomappers;

import com.ass.domain.dinner.Restaurant;
import com.ass.domain.dinner.RestaurantBuilder;
import com.ass.dto.CreateRestaurantRequestDto;
import com.ass.dto.RestaurantDto;
import com.ass.dto.RestaurantDtoBuilder;
import com.ass.dto.UpdateRestaurantRequestDto;
import org.springframework.stereotype.Component;

@Component
public class RestaurantDtoMapper {

    public RestaurantDto toDto(Restaurant restaurant) {
        return RestaurantDtoBuilder.builder()
                .id(restaurant.id())
                .name(restaurant.name())
                .mapsUrl(restaurant.mapsUrl())
                .enabled(restaurant.enabled())
                .build();
    }

    /** A new restaurant starts on. */
    public Restaurant toDomain(CreateRestaurantRequestDto createRestaurantRequestDto) {
        return RestaurantBuilder.builder()
                .name(createRestaurantRequestDto.name())
                .mapsUrl(createRestaurantRequestDto.mapsUrl())
                .enabled(true)
                .build();
    }

    public Restaurant toDomain(long id, UpdateRestaurantRequestDto updateRestaurantRequestDto) {
        return RestaurantBuilder.builder()
                .id(id)
                .name(updateRestaurantRequestDto.name())
                .mapsUrl(updateRestaurantRequestDto.mapsUrl())
                .enabled(updateRestaurantRequestDto.enabled())
                .build();
    }
}
