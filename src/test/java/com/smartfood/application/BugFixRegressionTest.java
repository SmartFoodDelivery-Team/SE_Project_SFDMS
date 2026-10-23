package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import com.smartfood.application.strategy.pricing.ExpressDeliveryPricingStrategy;
import com.smartfood.domain.driver.DriverStatus;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.exception.DeliveryPolicyException;
import com.smartfood.domain.exception.DriverAssignmentException;
import com.smartfood.domain.order.ExpressOrder;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class BugFixRegressionTest {
    @Mock
    private ClockService clock;
    @Mock
    private NotificationService notifications;

    private TestFixtures fixtures;
    private OrderService orderService;
    private DeliveryAssignmentService assignment;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures();
        when(clock.now()).thenReturn(TestFixtures.NOW);
        orderService = fixtures.orderService(clock, notifications);
        assignment = fixtures.assignmentService(notifications);
    }

    @Test
    void orderFromClosedRestaurantIsRejected() {
        OrderRequest request = new OrderRequest("c1", "r2", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m3", 1);
        assertThrows(DeliveryPolicyException.class, () -> orderService.placeOrder(request));
    }

    @Test
    void secondDriverCannotBeAssignedToSameOrder() {
        fixtures.drivers.save(new MotorcycleDriver("d1", "Dana", fixtures.restaurantAddress));
        MotorcycleDriver second = new MotorcycleDriver("d2", "Dor", fixtures.restaurantAddress);
        fixtures.drivers.save(second);
        Order order = place(OrderType.STANDARD);
        assignment.assignDriver(order.getId());
        assertThrows(DriverAssignmentException.class, () -> assignment.assignDriver(order.getId()));
        assertEquals(DriverStatus.AVAILABLE, second.getStatus());
    }

    @Test
    void expressOrderIsChargedExpressFeeOnlyOnce() {
        orderService.setPricingStrategy(new ExpressDeliveryPricingStrategy());
        Order order = place(OrderType.EXPRESS);
        BigDecimal expected = order.getSubtotal().add(order.getDeliveryFee()).add(ExpressOrder.EXPRESS_FEE);
        assertEquals(expected, order.getTotal());
    }

    private Order place(OrderType type) {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, type, null);
        request.addItem("m1", 1);
        return orderService.placeOrder(request);
    }
}
