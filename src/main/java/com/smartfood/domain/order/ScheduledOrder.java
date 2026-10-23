package com.smartfood.domain.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.user.Customer;

public class ScheduledOrder extends Order {
    private final LocalDateTime scheduledFor;

    public ScheduledOrder(String id, Customer customer, Restaurant restaurant, List<OrderItem> items,
                          Address deliveryAddress, LocalDateTime createdAt, LocalDateTime scheduledFor) {
        super(id, customer, restaurant, items, deliveryAddress, createdAt);
        this.scheduledFor = scheduledFor;
    }

    @Override
    public OrderType getType() {
        return OrderType.SCHEDULED;
    }

    @Override
    public BigDecimal typeSpecificSurcharge() {
        return BigDecimal.ZERO;
    }

    @Override
    public void validateTypeSpecificRules(ClockService clock) {
        if (scheduledFor == null) {
            throw new InvalidOrderException("Scheduled orders require a future delivery time");
        }
        if (!scheduledFor.isAfter(clock.now())) {
            throw new InvalidOrderException("Scheduled orders require a future delivery time");
        }
    }

    public LocalDateTime getScheduledFor() {
        return scheduledFor;
    }
}
