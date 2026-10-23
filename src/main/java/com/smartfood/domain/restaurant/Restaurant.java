package com.smartfood.domain.restaurant;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.smartfood.domain.common.Address;

public class Restaurant {
    private final String id;
    private final String name;
    private boolean open;
    private final Address address;
    private final DeliveryZone deliveryZone;
    private final BigDecimal minimumOrderValue;
    private final List<MenuItem> menu = new ArrayList<MenuItem>();

    public Restaurant(String id, String name, boolean open, Address address, DeliveryZone deliveryZone,
                      BigDecimal minimumOrderValue) {
        this.id = id;
        this.name = name;
        this.open = open;
        this.address = address;
        this.deliveryZone = deliveryZone;
        this.minimumOrderValue = minimumOrderValue;
    }

    public void addMenuItem(MenuItem item) {
        menu.add(item);
    }

    public List<MenuItem> getAvailableMenuItems() {
        List<MenuItem> available = new ArrayList<MenuItem>();
        for (MenuItem item : menu) {
            if (item.isAvailable()) {
                available.add(item);
            }
        }
        return Collections.unmodifiableList(available);
    }

    public MenuItem findMenuItem(String menuItemId) {
        for (MenuItem item : menu) {
            if (item.getId().equals(menuItemId)) {
                return item;
            }
        }
        return null;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public boolean isOpen() {
        return open;
    }

    public void setOpen(boolean open) {
        this.open = open;
    }

    public Address getAddress() {
        return address;
    }

    public DeliveryZone getDeliveryZone() {
        return deliveryZone;
    }

    public BigDecimal getMinimumOrderValue() {
        return minimumOrderValue;
    }

    public List<MenuItem> getMenu() {
        return Collections.unmodifiableList(menu);
    }
}