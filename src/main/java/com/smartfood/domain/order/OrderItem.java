package com.smartfood.domain.order;

import java.math.BigDecimal;

import com.smartfood.domain.restaurant.MenuItem;

public class OrderItem {
    private final MenuItem menuItem;
    private final int quantity;

    public OrderItem(MenuItem menuItem, int quantity) {
        this.menuItem = menuItem;
        this.quantity = quantity;
    }

    public BigDecimal lineTotal() {
        return menuItem.getPrice().multiply(BigDecimal.valueOf(quantity));
    }

    public MenuItem getMenuItem() {
        return menuItem;
    }

    public int getQuantity() {
        return quantity;
    }
}
