package com.smartfood.application;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.order.ExpressOrder;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderItem;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.order.ScheduledOrder;
import com.smartfood.domain.order.StandardOrder;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.user.Customer;

public class OrderFactory {
    public Order create(OrderType type, Customer customer, Restaurant restaurant, List<OrderItem> items,
                        Address deliveryAddress, LocalDateTime createdAt, LocalDateTime scheduledFor) {
        String id = UUID.randomUUID().toString();
        if (type == OrderType.EXPRESS) {
            return new ExpressOrder(id, customer, restaurant, items, deliveryAddress, createdAt);
        }
        if (type == OrderType.SCHEDULED) {
            return new ScheduledOrder(id, customer, restaurant, items, deliveryAddress, createdAt, scheduledFor);
        }
        return new StandardOrder(id, customer, restaurant, items, deliveryAddress, createdAt);
    }
}
