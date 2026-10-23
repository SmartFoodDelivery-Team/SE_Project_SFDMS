package com.smartfood.domain.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.user.Customer;

public class StandardOrder extends Order {
    public StandardOrder(String id, Customer customer, Restaurant restaurant, List<OrderItem> items,
                         Address deliveryAddress, LocalDateTime createdAt) {
        super(id, customer, restaurant, items, deliveryAddress, createdAt);
    }

    @Override
    public OrderType getType() {
        return OrderType.STANDARD;
    }

    @Override
    public BigDecimal typeSpecificSurcharge() {
        return BigDecimal.ZERO;
    }

    @Override
    public void validateTypeSpecificRules(ClockService clock) {
        // Standard orders follow the shared delivery policies only.
    }
}
