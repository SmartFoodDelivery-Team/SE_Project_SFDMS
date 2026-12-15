package com.smartfood.domain.driver;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.Order;

public abstract class Driver {
    private static final double MINUTES_PER_HOUR = 60.0;
    private final String id;
    private final String name;
    private DriverStatus status;
    private Address currentLocation;
    private final double speedKmh;

    protected Driver(String id, String name, Address currentLocation, double speedKmh) {
        this.id = id;
        this.name = name;
        this.currentLocation = currentLocation;
        this.speedKmh = speedKmh;
        this.status = DriverStatus.AVAILABLE;
    }

    public abstract DriverType getType();

    public abstract boolean canDeliver(Order order, double distanceKm);

    public boolean isAvailable() {
        return status == DriverStatus.AVAILABLE;
    }

    public void markBusy() {
        this.status = DriverStatus.BUSY;
    }

    public void markAvailable() {
        this.status = DriverStatus.AVAILABLE;
    }

    public double estimatedMinutes(double distanceKm) {
        return (distanceKm / speedKmh) * MINUTES_PER_HOUR;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public DriverStatus getStatus() {
        return status;
    }

    public Address getCurrentLocation() {
        return currentLocation;
    }

    public void setCurrentLocation(Address currentLocation) {
        this.currentLocation = currentLocation;
    }

    public double getSpeedKmh() {
        return speedKmh;
    }
}
