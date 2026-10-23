package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.smartfood.application.notification.NotificationService;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.exception.InvalidStateTransitionException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderStatus;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
class OrderCancelAndStatusTest {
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
    void pendingOrdersCanBeCancelled() {
        Order order = place();
        Order cancelled = orderService.cancelOrder(order.getId());
        assertEquals(OrderStatus.CANCELLED, cancelled.getStatus());
    }

    @Test
    void ordersInPreparationCannotBeCancelled() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        assertThrows(InvalidStateTransitionException.class, () -> orderService.cancelOrder(order.getId()));
    }

    @Test
    void validLifecycleTransitionsAreAccepted() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        orderService.updateStatus(order.getId(), OrderStatus.READY);
        orderService.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        Order delivered = orderService.updateStatus(order.getId(), OrderStatus.DELIVERED);
        assertEquals(OrderStatus.DELIVERED, delivered.getStatus());
    }

    @Test
    void invalidTransitionsAreRejected() {
        Order order = place();
        assertThrows(InvalidStateTransitionException.class,
                () -> orderService.updateStatus(order.getId(), OrderStatus.DELIVERED));
    }

    @Test
    void deliveredOrdersCannotBeModified() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        orderService.updateStatus(order.getId(), OrderStatus.READY);
        orderService.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        orderService.updateStatus(order.getId(), OrderStatus.DELIVERED);
        assertThrows(InvalidStateTransitionException.class,
                () -> orderService.updateStatus(order.getId(), OrderStatus.READY));
    }

    @Test
    void statusChangeNotifiesUsingMockService() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        verify(notifications, atLeastOnce()).notifyCustomer(eq("c1"), contains("CONFIRMED"));
        verify(notifications, atLeastOnce()).notifyRestaurant(eq("r1"), anyString());
    }

    @Test
    void customerIsNotifiedWhenOutForDeliveryAndDelivered() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        orderService.updateStatus(order.getId(), OrderStatus.READY);
        orderService.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        verify(notifications).notifyCustomer(eq("c1"), contains("out for delivery"));
        orderService.updateStatus(order.getId(), OrderStatus.DELIVERED);
        verify(notifications).notifyCustomer(eq("c1"), contains("delivered"));
    }
    @Test
    void skippingAStageIsRejected() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        assertThrows(InvalidStateTransitionException.class,
                () -> orderService.updateStatus(order.getId(), OrderStatus.READY));
    }

    @Test
    void goingBackwardsIsRejected() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        assertThrows(InvalidStateTransitionException.class,
                () -> orderService.updateStatus(order.getId(), OrderStatus.PENDING));
    }

    @Test
    void deliveredOrdersCannotBeCancelled() {
        Order order = place();
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        orderService.updateStatus(order.getId(), OrderStatus.PREPARING);
        orderService.updateStatus(order.getId(), OrderStatus.READY);
        orderService.updateStatus(order.getId(), OrderStatus.OUT_FOR_DELIVERY);
        orderService.updateStatus(order.getId(), OrderStatus.DELIVERED);
        assertThrows(InvalidStateTransitionException.class, () -> orderService.cancelOrder(order.getId()));
    }

    @Test
    void cancelledOrdersCannotBeUpdated() {
        Order order = place();
        orderService.cancelOrder(order.getId());
        assertThrows(InvalidStateTransitionException.class,
                () -> orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED));
    }
    @Test
    void driverIsNotifiedOnStatusChange() {
        fixtures.drivers.save(new MotorcycleDriver("d1", "Dana", fixtures.restaurantAddress));
        Order order = place();
        fixtures.assignmentService(notifications).assignDriver(order.getId());
        orderService.updateStatus(order.getId(), OrderStatus.CONFIRMED);
        verify(notifications, atLeastOnce()).notifyDriver(eq("d1"), anyString());
    }
    private Order place() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        return orderService.placeOrder(request);
    }
}
