package com.smartfood.persistence;

import java.util.List;

import com.smartfood.domain.restaurant.Restaurant;

public interface RestaurantRepository {
    void save(Restaurant restaurant);

    Restaurant findById(String id);

    List<Restaurant> findAll();
}
