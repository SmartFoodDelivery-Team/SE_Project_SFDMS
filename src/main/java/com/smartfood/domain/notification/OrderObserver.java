package com.smartfood.domain.notification;

import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;

public interface OrderObserver {
    void onOrderChanged(Order order, OrderStatus previousStatus, OrderStatus currentStatus);
}
