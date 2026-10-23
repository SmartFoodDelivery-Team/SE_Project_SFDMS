package com.smartfood.domain;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;

import org.junit.jupiter.api.Test;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.driver.BicycleDriver;
import com.smartfood.domain.driver.CarDriver;
import com.smartfood.domain.driver.ElectricVehicleDriver;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.StandardOrder;
import com.smartfood.domain.restaurant.DeliveryZone;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;

class DriverTypeRulesTest {
    private final Address here = new Address("1", "City", 32.08, 34.78);
    private final Customer customer = new Customer("c", "u", "p", "N", "e@e", here);
    private final Restaurant restaurant = new Restaurant("r", "R", true, here, new DeliveryZone(here, 20),
            BigDecimal.ONE);
    private final MenuItem item = new MenuItem("m", "Pizza", new BigDecimal("10"), true);

    @Test
    void bicycleHasLimitedDistance() {
        BicycleDriver bike = new BicycleDriver("b", "Bike", here);
        Order order = smallOrder();
        assertTrue(bike.canDeliver(order, 4.9));
        assertFalse(bike.canDeliver(order, 5.1));
    }

    @Test
    void motorcycleSupportsMediumDistance() {
        MotorcycleDriver moto = new MotorcycleDriver("m", "Moto", here);
        Order order = smallOrder();
        assertTrue(moto.canDeliver(order, 14.9));
        assertFalse(moto.canDeliver(order, 15.1));
    }

    @Test
    void carSupportsLargeOrders() {
        Order large = new StandardOrder("o", customer, restaurant,
                Collections.singletonList(new OrderItem(item, 10)), here, LocalDateTime.now());
        assertTrue(CarDriver.isLargeOrder(large));
        assertTrue(new CarDriver("c", "Car", here).canDeliver(large, 30));
    }

    @Test
    void electricVehicleRequiresSufficientRange() {
        ElectricVehicleDriver ev = new ElectricVehicleDriver("ev", "Eve", here, 8.0);
        Order order = smallOrder();
        assertTrue(ev.canDeliver(order, 7.5));
        assertFalse(ev.canDeliver(order, 8.5));
    }

    private Order smallOrder() {
        return new StandardOrder("o", customer, restaurant,
                Collections.singletonList(new OrderItem(item, 1)), here, LocalDateTime.now());
    }
}
