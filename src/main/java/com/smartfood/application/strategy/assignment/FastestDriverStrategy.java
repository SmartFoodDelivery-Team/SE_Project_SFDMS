package com.smartfood.application.strategy.assignment;

import java.util.List;

import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.order.Order;

public class FastestDriverStrategy implements DriverSelectionStrategy {
    @Override
    public String name() {
        return "FASTEST";
    }

    @Override
    public Driver select(List<Driver> eligibleDrivers, Order order) {
        Driver fastest = null;
        double bestMinutes = Double.MAX_VALUE;
        for (Driver driver : eligibleDrivers) {
            double toRestaurant = GeoUtils.distanceKm(driver.getCurrentLocation(), order.getRestaurant().getAddress());
            double minutes = driver.estimatedMinutes(toRestaurant);
            if (minutes < bestMinutes) {
                bestMinutes = minutes;
                fastest = driver;
            }
        }
        return fastest;
    }
}
