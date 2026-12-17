package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.smartfood.application.notification.LoggingNotificationService;
import com.smartfood.application.time.SystemClockService;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderType;
import com.smartfood.support.TestFixtures;

class OrderRepositoryFindAllTest {

    @Test
    void findAllReturnsEveryPlacedOrder() {
        TestFixtures fixtures = new TestFixtures();
        OrderService service = fixtures.orderService(new SystemClockService(), new LoggingNotificationService());
        assertTrue(fixtures.orders.findAll().isEmpty());

        Order first = place(service, fixtures);
        Order second = place(service, fixtures);

        List<Order> all = fixtures.orders.findAll();
        assertEquals(2, all.size());
        assertTrue(all.contains(first));
        assertTrue(all.contains(second));
    }

    private static Order place(OrderService service, TestFixtures fixtures) {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD,
                LocalDateTime.now().plusHours(1));
        request.addItem("m1", 1);
        return service.placeOrder(request);
    }
}
