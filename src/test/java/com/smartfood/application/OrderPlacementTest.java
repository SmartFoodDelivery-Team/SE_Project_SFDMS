package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.smartfood.application.notification.NotificationService;
import com.smartfood.domain.exception.DeliveryPolicyException;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderPlacementTest {
    @Mock
    private ClockService clock;
    @Mock
    private NotificationService notifications;

    private TestFixtures fixtures;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures();
        when(clock.now()).thenReturn(TestFixtures.NOW);
        orderService = fixtures.orderService(clock, notifications);
    }

    @Test
    void placeOrderCreatesPendingRecordWithCorrectTotal() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 2);
        Order order = orderService.placeOrder(request);
        assertNotNull(order.getId());
        assertEquals(OrderStatus.PENDING, order.getStatus());
        assertEquals(new BigDecimal("36.00"), order.getSubtotal());
        assertEquals(order.getSubtotal().add(order.getDeliveryFee()), order.getTotal());
    }

    @Test
    void unavailableItemsAreRejected() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m2", 1);
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void emptyOrdersAreRejected() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void invalidQuantitiesAreRejected() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 0);
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void restaurantsOutsideDeliveryZoneAreRejected() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.farAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        assertThrows(DeliveryPolicyException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void ordersBelowMinimumValueAreRejected() {
        fixtures.pizza.setAvailable(true);
        fixtures.restaurant.addMenuItem(new com.smartfood.domain.restaurant.MenuItem(
                "cheap", "Water", new BigDecimal("1.00"), true));
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("cheap", 1);
        assertThrows(DeliveryPolicyException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void invalidDeliveryAddressesAreRejected() {
        OrderRequest request = new OrderRequest("c1", "r1",
                new com.smartfood.domain.common.Address(" ", "", 200, 400), OrderType.STANDARD, null);
        request.addItem("m1", 1);
        assertThrows(DeliveryPolicyException.class, () -> orderService.placeOrder(request));
    }
    @Test
    void scheduledOrderWithoutTimeIsRejected() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.SCHEDULED, null);
        request.addItem("m1", 1);
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request));
    }
}
