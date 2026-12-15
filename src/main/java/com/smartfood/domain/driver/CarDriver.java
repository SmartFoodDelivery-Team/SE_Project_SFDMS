package com.smartfood.domain.driver;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;

public class CarDriver extends Driver {
    public static final int LARGE_ORDER_ITEM_THRESHOLD = 8;
    public static final double SPEED_KMH = 35.0;

    public CarDriver(String id, String name, Address currentLocation) {
        super(id, name, currentLocation, SPEED_KMH);
    }

    @Override
    public DriverType getType() {
        return DriverType.CAR;
    }

    @Override
    public boolean canDeliver(Order order, double distanceKm) {
        return true;
    }

    public static boolean isLargeOrder(Order order) {
        int quantity = 0;
        for (OrderItem item : order.getItems()) {
            quantity += item.getQuantity();
        }
        return quantity >= LARGE_ORDER_ITEM_THRESHOLD;
    }
}
