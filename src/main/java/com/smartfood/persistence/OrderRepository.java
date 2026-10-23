package com.smartfood.persistence;

import com.smartfood.domain.order.Order;

public interface OrderRepository {
    void save(Order order);

    Order findById(String id);
}
