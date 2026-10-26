package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.strategy.assignment.FastestDriverStrategy;
import com.smartfood.application.strategy.assignment.NearestDriverStrategy;
import com.smartfood.domain.driver.BicycleDriver;
import com.smartfood.domain.driver.Driver;
import com.smartfood.domain.driver.DriverStatus;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.exception.DriverAssignmentException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
class DeliveryAssignmentServiceTest {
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
    void onlyAvailableDriversAreAssignedAndMarkedBusy() {
        MotorcycleDriver available = new MotorcycleDriver("d-avail", "Dana", fixtures.restaurantAddress);
        MotorcycleDriver busy = new MotorcycleDriver("d-busy", "Busy Bob", fixtures.restaurantAddress);
        busy.markBusy();
        fixtures.drivers.save(available);
        fixtures.drivers.save(busy);

        Order order = place();
        Driver assigned = assignment.assignDriver(order.getId());
        assertEquals("d-avail", assigned.getId());
        assertEquals(DriverStatus.BUSY, assigned.getStatus());
        assertEquals("d-avail", orderService.getOrder(order.getId()).getAssignedDriver().getId());
    }

    @Test
    void nearestStrategySelectsClosestEligibleDriver() {
        fixtures.drivers.save(new MotorcycleDriver("far", "Far", fixtures.farAddress));
        fixtures.drivers.save(new MotorcycleDriver("near", "Near", fixtures.nearbyAddress));
        assignment.setSelectionStrategy(new NearestDriverStrategy());
        Order order = place();
        Driver assigned = assignment.assignDriver(order.getId());
        assertEquals("NEAREST", assignment.getSelectionStrategy().name());
        assertEquals("near", assigned.getId());
    }

    @Test
    void fastestStrategySelectsHighestEffectiveSpeed() {
        fixtures.drivers.save(new BicycleDriver("bike", "Bike", fixtures.restaurantAddress));
        fixtures.drivers.save(new MotorcycleDriver("moto", "Moto", fixtures.restaurantAddress));
        assignment.setSelectionStrategy(new FastestDriverStrategy());
        Order order = place();
        Driver assigned = assignment.assignDriver(order.getId());
        assertEquals("FASTEST", assignment.getSelectionStrategy().name());
        assertEquals("moto", assigned.getId());
    }

    @Test
    void assignmentRejectedWhenNoDriverAvailable() {
        Order order = place();
        assertThrows(DriverAssignmentException.class, () -> assignment.assignDriver(order.getId()));
    }

    @Test
    void customerIsNotifiedWhenDriverAssigned() {
        fixtures.drivers.save(new MotorcycleDriver("d1", "Dana", fixtures.restaurantAddress));
        Order order = place();
        assignment.assignDriver(order.getId());
        verify(notifications).notifyCustomer(eq("c1"), contains("assigned"));
    }

    private Order place() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        return orderService.placeOrder(request);
    }
}
