package com.smartfood.application.notification;

import com.smartfood.domain.notification.OrderObserver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;

public class DriverNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public DriverNotificationObserver(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderChanged(Order order, OrderStatus previousStatus, OrderStatus currentStatus) {
        if (order.getAssignedDriver() == null) {
            return;
        }
        notificationService.notifyDriver(order.getAssignedDriver().getId(),
                "Order " + order.getId() + " is now " + currentStatus);
    }
}
