package com.smartfood.domain.order;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.restaurant.Restaurant;
import com.smartfood.domain.time.ClockService;
import com.smartfood.domain.user.Customer;

public class ExpressOrder extends Order {
    public static final BigDecimal EXPRESS_FEE = new BigDecimal("4.50");

    public ExpressOrder(String id, Customer customer, Restaurant restaurant, List<OrderItem> items,
                        Address deliveryAddress, LocalDateTime createdAt) {
        super(id, customer, restaurant, items, deliveryAddress, createdAt);
    }

    @Override
    public OrderType getType() {
        return OrderType.EXPRESS;
    }

    @Override
    public BigDecimal typeSpecificSurcharge() {
        return EXPRESS_FEE;
    }

    @Override
    public void validateTypeSpecificRules(ClockService clock) {
        // Express orders always carry the additional delivery fee.
    }
}
