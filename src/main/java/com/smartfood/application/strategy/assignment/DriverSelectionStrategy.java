package com.smartfood.application.strategy.assignment;

import java.util.List;

import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.order.Order;

public interface DriverSelectionStrategy {
    String name();

    Driver select(List<Driver> eligibleDrivers, Order order);
}
