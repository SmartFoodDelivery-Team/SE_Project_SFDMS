package com.smartfood.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.persistence.RestaurantRepository;

public class InMemoryRestaurantRepository implements RestaurantRepository {
    private final ConcurrentHashMap<String, Restaurant> byId = new ConcurrentHashMap<String, Restaurant>();

    @Override
    public void save(Restaurant restaurant) {
        byId.put(restaurant.getId(), restaurant);
    }

    @Override
    public Restaurant findById(String id) {
        return byId.get(id);
    }

    @Override
    public List<Restaurant> findAll() {
        return new ArrayList<Restaurant>(byId.values());
    }
}
