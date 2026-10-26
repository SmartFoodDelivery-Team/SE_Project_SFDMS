package com.smartfood.application.strategy.assignment;

import java.util.List;

import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.order.Order;

public class NearestDriverStrategy implements DriverSelectionStrategy {
    @Override
    public String name() {
        return "NEAREST";
    }

    @Override
    public Driver select(List<Driver> eligibleDrivers, Order order) {
        Driver nearest = null;
        double best = Double.MAX_VALUE;
        for (Driver driver : eligibleDrivers) {
            double distance = GeoUtils.distanceKm(driver.getCurrentLocation(), order.getRestaurant().getAddress());
            if (distance < best) {
                best = distance;
                nearest = driver;
            }
        }
        return nearest;
    }
}
