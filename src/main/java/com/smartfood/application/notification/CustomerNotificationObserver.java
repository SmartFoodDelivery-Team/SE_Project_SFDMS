package com.smartfood.application.notification;

import com.smartfood.domain.notification.OrderObserver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;

public class CustomerNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public CustomerNotificationObserver(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderChanged(Order order, OrderStatus previousStatus, OrderStatus currentStatus) {
        String message = "Order " + order.getId() + " status changed from " + previousStatus + " to " + currentStatus;
        if (currentStatus == OrderStatus.OUT_FOR_DELIVERY) {
            message = "Order " + order.getId() + " is out for delivery";
        } else if (currentStatus == OrderStatus.DELIVERED) {
            message = "Order " + order.getId() + " has been delivered";
        }
        notificationService.notifyCustomer(order.getCustomer().getId(), message);
    }

    public void notifyDriverAssigned(Order order) {
        String driverName = order.getAssignedDriver() == null ? "a driver" : order.getAssignedDriver().getName();
        notificationService.notifyCustomer(order.getCustomer().getId(),
                "Driver " + driverName + " assigned to order " + order.getId());
    }
}
