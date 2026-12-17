package com.smartfood.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import com.smartfood.domain.order.Order;
import com.smartfood.persistence.OrderRepository;

public class InMemoryOrderRepository implements OrderRepository {
    private final ConcurrentHashMap<String, Order> byId = new ConcurrentHashMap<String, Order>();

    @Override
    public void save(Order order) {
        byId.put(order.getId(), order);
    }

    @Override
    public Order findById(String id) {
        return byId.get(id);
    }

    @Override
    public List<Order> findAll() {
        return new ArrayList<Order>(byId.values());
    }
}
