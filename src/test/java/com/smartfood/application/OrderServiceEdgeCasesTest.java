package com.smartfood.application;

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
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceEdgeCasesTest {
    @Mock private ClockService clock;
    @Mock private NotificationService notifications;
    private TestFixtures fixtures;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures();
        when(clock.now()).thenReturn(TestFixtures.NOW);
        orderService = fixtures.orderService(clock, notifications);
    }

    private OrderRequest request(String customerId, String restaurantId, String itemId) {
        OrderRequest r = new OrderRequest(customerId, restaurantId, fixtures.nearbyAddress, OrderType.STANDARD, null);
        r.addItem(itemId, 1);
        return r;
    }

    @Test
    void unknownCustomerIsRejected() {
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request("ghost", "r1", "m1")));
    }

    @Test
    void managerCannotPlaceOrders() {
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request("mgr1", "r1", "m1")));
    }

    @Test
    void unknownRestaurantIsRejected() {
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request("c1", "nope", "m1")));
    }

    @Test
    void unknownMenuItemIsRejected() {
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(request("c1", "r1", "nope")));
    }

    @Test
    void nullAddressIsRejected() {
        OrderRequest r = new OrderRequest("c1", "r1", null, OrderType.STANDARD, null);
        r.addItem("m1", 1);
        assertThrows(DeliveryPolicyException.class, () -> orderService.placeOrder(r));
    }

    @Test
    void operationsOnUnknownOrderAreRejected() {
        assertThrows(InvalidOrderException.class, () -> orderService.getOrder("x"));
        assertThrows(InvalidOrderException.class, () -> orderService.cancelOrder("x"));
        assertThrows(InvalidOrderException.class, () -> orderService.updateStatus("x", OrderStatus.CONFIRMED));
        assertThrows(InvalidOrderException.class, () -> fixtures.assignmentService(notifications).assignDriver("x"));
        assertThrows(InvalidOrderException.class,
                () -> fixtures.paymentService().processCashPayment("x", BigDecimal.TEN));
    }
}