package com.smartfood.domain.driver;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.Order;

public class BicycleDriver extends Driver {
    public static final double MAX_DISTANCE_KM = 5.0;
    public static final double SPEED_KMH = 15.0;

    public BicycleDriver(String id, String name, Address currentLocation) {
        super(id, name, currentLocation, SPEED_KMH);
    }

    @Override
    public DriverType getType() {
        return DriverType.BICYCLE;
    }

    @Override
    public boolean canDeliver(Order order, double distanceKm) {
        return distanceKm <= MAX_DISTANCE_KM;
    }
}
