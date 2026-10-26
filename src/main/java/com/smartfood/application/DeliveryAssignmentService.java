package com.smartfood.application;

import java.util.ArrayList;
import java.util.List;

import com.smartfood.application.notification.CustomerNotificationObserver;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.strategy.assignment.DriverSelectionStrategy;
import com.smartfood.domain.common.GeoUtils;
import com.smartfood.domain.driver.CarDriver;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.exception.DriverAssignmentException;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.order.Order;
import com.smartfood.persistence.DriverRepository;
import com.smartfood.persistence.OrderRepository;

public class DeliveryAssignmentService {
    private final OrderRepository orderRepository;
    private final DriverRepository driverRepository;
    private final NotificationService notificationService;
    private DriverSelectionStrategy selectionStrategy;

    public DeliveryAssignmentService(OrderRepository orderRepository, DriverRepository driverRepository,
                                     NotificationService notificationService,
                                     DriverSelectionStrategy selectionStrategy) {
        this.orderRepository = orderRepository;
        this.driverRepository = driverRepository;
        this.notificationService = notificationService;
        this.selectionStrategy = selectionStrategy;
    }

    public void setSelectionStrategy(DriverSelectionStrategy selectionStrategy) {
        this.selectionStrategy = selectionStrategy;
    }

    public Driver assignDriver(String orderId) {
        Order order = orderRepository.findById(orderId);
        if (order == null) {
            throw new InvalidOrderException("Order not found");
        }
        order.assertModifiable();
        if (order.getAssignedDriver() != null) {
            throw new DriverAssignmentException("Order already has an assigned driver");
        }
        List<Driver> eligible = eligibleDrivers(order);
        Driver selected = selectionStrategy.select(eligible, order);
        if (selected == null) {
            throw new DriverAssignmentException("No available driver");
        }
        selected.markBusy();
        order.assignDriver(selected);
        driverRepository.save(selected);
        orderRepository.save(order);
        new CustomerNotificationObserver(notificationService).notifyDriverAssigned(order);
        return selected;
    }

    public DriverSelectionStrategy getSelectionStrategy() {
        return selectionStrategy;
    }

    private List<Driver> eligibleDrivers(Order order) {
        double distance = GeoUtils.distanceKm(order.getRestaurant().getAddress(), order.getDeliveryAddress());
        boolean large = CarDriver.isLargeOrder(order);
        List<Driver> eligible = new ArrayList<Driver>();
        for (Driver driver : driverRepository.findAll()) {
            if (!driver.isAvailable()) {
                continue;
            }
            if (large && !(driver instanceof CarDriver)) {
                continue;
            }
            if (driver.canDeliver(order, distance)) {
                eligible.add(driver);
            }
        }
        return eligible;
    }
}
