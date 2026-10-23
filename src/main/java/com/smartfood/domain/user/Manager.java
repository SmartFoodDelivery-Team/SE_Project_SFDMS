package com.smartfood.domain.user;

public class Manager extends User {
    private final String restaurantId;

    public Manager(String id, String username, String password, String restaurantId) {
        super(id, username, password, Role.MANAGER);
        this.restaurantId = restaurantId;
    }

    public String getRestaurantId() {
        return restaurantId;
    }
}
