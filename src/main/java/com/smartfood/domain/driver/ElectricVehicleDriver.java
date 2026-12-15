package com.smartfood.domain.driver;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.Order;

public class ElectricVehicleDriver extends Driver {
    public static final double SPEED_KMH = 30.0;

    private double remainingRangeKm;

    public ElectricVehicleDriver(String id, String name, Address currentLocation, double remainingRangeKm) {
        super(id, name, currentLocation, SPEED_KMH);
        this.remainingRangeKm = remainingRangeKm;
    }

    @Override
    public DriverType getType() {
        return DriverType.ELECTRIC_VEHICLE;
    }

    @Override
    public boolean canDeliver(Order order, double distanceKm) {
        return remainingRangeKm >= distanceKm;
    }

    public double getRemainingRangeKm() {
        return remainingRangeKm;
    }

    public void setRemainingRangeKm(double remainingRangeKm) {
        this.remainingRangeKm = remainingRangeKm;
    }
}
