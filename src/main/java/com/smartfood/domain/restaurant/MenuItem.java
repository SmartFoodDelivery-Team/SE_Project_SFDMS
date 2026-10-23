package com.smartfood.domain.restaurant;

import java.math.BigDecimal;

public class MenuItem {
    private final String id;
    private final String name;
    private final BigDecimal price;
    private boolean available;

    public MenuItem(String id, String name, BigDecimal price, boolean available) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.available = available;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public BigDecimal getPrice() {
        return price;
    }

    public boolean isAvailable() {
        return available;
    }

    public void setAvailable(boolean available) {
        this.available = available;
    }
}
