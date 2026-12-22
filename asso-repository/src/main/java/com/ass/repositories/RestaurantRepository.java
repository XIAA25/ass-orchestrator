package com.ass.repositories;

import com.ass.entities.RestaurantEntity;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RestaurantRepository extends JpaRepository<RestaurantEntity, Long> {

    @Query("select r from RestaurantEntity r order by lower(r.name)")
    List<RestaurantEntity> findAllOrderByName();

    @Query("select r from RestaurantEntity r where lower(r.name) = lower(:name)")
    Optional<RestaurantEntity> findByNameIgnoreCase(@Param("name") String name);
}
