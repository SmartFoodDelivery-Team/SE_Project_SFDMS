package com.smartfood.application;

import java.util.ArrayList;
import java.util.List;

import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.persistence.RestaurantRepository;

public class CatalogService {
    private final RestaurantRepository restaurantRepository;

    public CatalogService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    public List<Restaurant> viewAvailableRestaurants() {
        List<Restaurant> open = new ArrayList<Restaurant>();
        for (Restaurant restaurant : restaurantRepository.findAll()) {
            if (restaurant.isOpen()) {
                open.add(restaurant);
            }
        }
        return open;
    }

    public List<MenuItem> viewRestaurantMenu(String restaurantId) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId);
        if (restaurant == null) {
            throw new InvalidOrderException("Restaurant not found");
        }
        return restaurant.getAvailableMenuItems();
    }
}
