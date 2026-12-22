package com.ass.repositories;

import com.ass.domain.dinner.Restaurant;
import com.ass.entities.RestaurantEntity;
import com.ass.entitymappers.RestaurantEntityMapper;
import com.ass.exceptions.RestaurantNotFoundException;
import com.ass.genericrepositories.RestaurantCoreRepository;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Repository;

@Repository
public class RestaurantRepositoryImpl implements RestaurantCoreRepository {

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private RestaurantEntityMapper restaurantEntityMapper;

    @Override
    public List<Restaurant> findAll() {
        return restaurantRepository.findAllOrderByName().stream()
                .map(restaurantEntityMapper::toDomain)
                .toList();
    }

    @Override
    public Optional<Restaurant> findById(long id) {
        return restaurantRepository.findById(id).map(restaurantEntityMapper::toDomain);
    }

    @Override
    public Optional<Restaurant> findByNameIgnoreCase(String name) {
        return restaurantRepository.findByNameIgnoreCase(name).map(restaurantEntityMapper::toDomain);
    }

    @Override
    public Restaurant save(Restaurant restaurant) {
        RestaurantEntity restaurantEntity = restaurant.id() == null
                ? new RestaurantEntity()
                : restaurantRepository
                        .findById(restaurant.id())
                        .orElseThrow(() -> new RestaurantNotFoundException(restaurant.id()));
        restaurantEntityMapper.copyToEntity(restaurant, restaurantEntity);
        return restaurantEntityMapper.toDomain(restaurantRepository.save(restaurantEntity));
    }
}
