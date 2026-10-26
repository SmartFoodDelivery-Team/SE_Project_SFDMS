package com.smartfood.application.notification;

import com.smartfood.domain.notification.OrderObserver;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;

public class RestaurantNotificationObserver implements OrderObserver {
    private final NotificationService notificationService;

    public RestaurantNotificationObserver(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @Override
    public void onOrderChanged(Order order, OrderStatus previousStatus, OrderStatus currentStatus) {
        notificationService.notifyRestaurant(order.getRestaurant().getId(),
                "Order " + order.getId() + " is now " + currentStatus);
    }
}
