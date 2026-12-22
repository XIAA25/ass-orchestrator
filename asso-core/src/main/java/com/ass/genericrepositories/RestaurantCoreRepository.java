package com.ass.genericrepositories;

import com.ass.domain.dinner.Restaurant;
import java.util.List;
import java.util.Optional;

public interface RestaurantCoreRepository {

    /** Sorted by name, ignoring case. */
    List<Restaurant> findAll();

    Optional<Restaurant> findById(long id);

    Optional<Restaurant> findByNameIgnoreCase(String name);

    /** Inserts a new restaurant (null id) or updates an existing one. */
    Restaurant save(Restaurant restaurant);
}
