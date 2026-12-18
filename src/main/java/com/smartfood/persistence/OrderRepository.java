package com.smartfood.persistence;

import java.util.List;

import com.smartfood.domain.order.Order;

public interface OrderRepository {
    void save(Order order);

    Order findById(String id);

    /** @return every stored order (newest ordering is up to the caller). */
    List<Order> findAll();
}
