package com.smartfood.domain.order;

import java.util.Collections;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

public final class OrderStatusMachine {
    private static final Map<OrderStatus, Set<OrderStatus>> ALLOWED;

    static {
        EnumMap<OrderStatus, Set<OrderStatus>> map = new EnumMap<OrderStatus, Set<OrderStatus>>(OrderStatus.class);
        map.put(OrderStatus.PENDING, EnumSet.of(OrderStatus.CONFIRMED, OrderStatus.CANCELLED));
        map.put(OrderStatus.CONFIRMED, EnumSet.of(OrderStatus.PREPARING));
        map.put(OrderStatus.PREPARING, EnumSet.of(OrderStatus.READY));
        map.put(OrderStatus.READY, EnumSet.of(OrderStatus.OUT_FOR_DELIVERY));
        map.put(OrderStatus.OUT_FOR_DELIVERY, EnumSet.of(OrderStatus.DELIVERED));
        map.put(OrderStatus.DELIVERED, Collections.<OrderStatus>emptySet());
        map.put(OrderStatus.CANCELLED, Collections.<OrderStatus>emptySet());
        ALLOWED = Collections.unmodifiableMap(map);
    }

    private OrderStatusMachine() {
    }

    public static boolean isAllowed(OrderStatus from, OrderStatus to) {
        Set<OrderStatus> next = ALLOWED.get(from);
        return next != null && next.contains(to);
    }
}
