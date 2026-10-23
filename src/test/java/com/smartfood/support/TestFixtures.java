package com.smartfood.support;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import com.smartfood.application.DeliveryAssignmentService;
import com.smartfood.application.OrderFactory;
import com.smartfood.application.OrderService;
import com.smartfood.application.PaymentService;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.payment.CashPaymentGateway;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.assignment.NearestDriverStrategy;
import com.smartfood.application.strategy.pricing.NormalPricingStrategy;
import com.smartfood.domain.common.Address;
import com.smartfood.domain.restaurant.DeliveryZone;
import com.smartfood.domain.restaurant.MenuItem;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.Manager;
import com.smartfood.persistence.memory.InMemoryDriverRepository;
import com.smartfood.persistence.memory.InMemoryOrderRepository;
import com.smartfood.persistence.memory.InMemoryRestaurantRepository;
import com.smartfood.persistence.memory.InMemoryUserRepository;

public class TestFixtures {
    public static final LocalDateTime NOW = LocalDateTime.of(2026, 10, 11, 12, 0);

    public final Address restaurantAddress = new Address("1 Main St", "Tel Aviv", 32.0853, 34.7818);
    public final Address nearbyAddress = new Address("12 Oak Ave", "Tel Aviv", 32.0900, 34.7850);
    public final Address farAddress = new Address("99 Remote Rd", "Haifa", 32.7940, 34.9896);

    public final InMemoryUserRepository users = new InMemoryUserRepository();
    public final InMemoryRestaurantRepository restaurants = new InMemoryRestaurantRepository();
    public final InMemoryOrderRepository orders = new InMemoryOrderRepository();
    public final InMemoryDriverRepository drivers = new InMemoryDriverRepository();

    public final Customer customer;
    public final Manager manager;
    public final Restaurant restaurant;
    public final MenuItem pizza;
    public final MenuItem soldOut;

    public TestFixtures() {
        restaurant = new Restaurant("r1", "Open Oven", true, restaurantAddress,
                new DeliveryZone(restaurantAddress, 8.0), new BigDecimal("15.00"));
        pizza = new MenuItem("m1", "Margherita", new BigDecimal("18.00"), true);
        soldOut = new MenuItem("m2", "Sold Out Special", new BigDecimal("22.00"), false);
        restaurant.addMenuItem(pizza);
        restaurant.addMenuItem(soldOut);
        restaurants.save(restaurant);

        Restaurant closed = new Restaurant("r2", "Night Kitchen", false, restaurantAddress,
                new DeliveryZone(restaurantAddress, 8.0), new BigDecimal("10.00"));
        closed.addMenuItem(new MenuItem("m3", "Pasta", new BigDecimal("14.00"), true));
        restaurants.save(closed);

        customer = new Customer("c1", "alice", "secret", "Alice", "alice@example.com", nearbyAddress);
        manager = new Manager("mgr1", "bob", "manager", "r1");
        users.save(customer);
        users.save(manager);
    }

    public OrderService orderService(ClockService clock, NotificationService notifications) {
        return new OrderService(users, restaurants, orders, clock, notifications, new DeliveryCostCalculator(),
                new OrderFactory(), new NormalPricingStrategy());
    }

    public DeliveryAssignmentService assignmentService(NotificationService notifications) {
        return new DeliveryAssignmentService(orders, drivers, notifications, new NearestDriverStrategy());
    }

    public PaymentService paymentService() {
        return new PaymentService(orders, new CashPaymentGateway());
    }
}
