package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.pricing.DeliveryCostCalculator;
import com.smartfood.application.strategy.pricing.ExpressDeliveryPricingStrategy;
import com.smartfood.application.strategy.pricing.NormalPricingStrategy;
import com.smartfood.application.strategy.pricing.PeakHourPricingStrategy;
import com.smartfood.application.strategy.pricing.PromotionalPricingStrategy;
import com.smartfood.domain.driver.BicycleDriver;
import com.smartfood.domain.driver.CarDriver;
import com.smartfood.domain.driver.ElectricVehicleDriver;
import com.smartfood.domain.driver.MotorcycleDriver;
import com.smartfood.domain.exception.DriverAssignmentException;
import com.smartfood.domain.exception.InvalidOrderException;
import com.smartfood.domain.exception.PaymentException;
import com.smartfood.domain.order.ExpressOrder;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.payment.PaymentStatus;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class PricingPaymentAndTypesTest {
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
    void deliveryFeeIsDistanceBasedAndIncludedInBill() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        Order order = orderService.placeOrder(request);
        assertTrue(order.getDeliveryFee().compareTo(DeliveryCostCalculator.BASE_FEE) >= 0);
        assertEquals(order.getSubtotal().add(order.getDeliveryFee()), order.getTotal());
    }

    @Test
    void peakHourPricingIsApplied() {
        orderService.setPricingStrategy(new PeakHourPricingStrategy());
        Order order = placeStandard();
        BigDecimal expectedSubtotal = new BigDecimal("21.60");
        assertEquals("PEAK_HOUR", orderService.getPricingStrategy().name());
        assertEquals(expectedSubtotal.add(order.getDeliveryFee()), order.getTotal());
    }

    @Test
    void promotionalDiscountIsApplied() {
        orderService.setPricingStrategy(new PromotionalPricingStrategy(new BigDecimal("0.10")));
        Order order = placeStandard();
        BigDecimal discounted = new BigDecimal("16.20");
        assertEquals("PROMOTIONAL", orderService.getPricingStrategy().name());
        assertEquals(discounted.add(order.getDeliveryFee()), order.getTotal());
    }

    @Test
    void expressDeliveryPricingAddsSurcharge() {
        orderService.setPricingStrategy(new ExpressDeliveryPricingStrategy());
        Order order = placeStandard();
        assertEquals(order.getSubtotal().add(order.getDeliveryFee()).add(ExpressDeliveryPricingStrategy.EXPRESS_SURCHARGE),
                order.getTotal());
    }

    @Test
    void normalPricingIsIdentity() {
        orderService.setPricingStrategy(new NormalPricingStrategy());
        Order order = placeStandard();
        assertEquals("NORMAL", orderService.getPricingStrategy().name());
        assertEquals(order.getSubtotal().add(order.getDeliveryFee()), order.getTotal());
    }

    @Test
    void validCashPaymentIsProcessed() {
        Order order = placeStandard();
        Payment payment = fixtures.paymentService().processCashPayment(order.getId(), order.getTotal());
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
        assertEquals(order.getTotal(), payment.getAmount());
    }

    @Test
    void invalidCashPaymentIsRejectedAndRecorded() {
        Order order = placeStandard();
        assertThrows(PaymentException.class,
                () -> fixtures.paymentService().processCashPayment(order.getId(), order.getTotal().subtract(BigDecimal.ONE)));
        assertEquals(PaymentStatus.FAILED, orderService.getOrder(order.getId()).getPayment().getStatus());
    }

    @Test
    void expressOrdersRequireAdditionalFee() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.EXPRESS, null);
        request.addItem("m1", 1);
        Order order = orderService.placeOrder(request);
        assertEquals(OrderType.EXPRESS, order.getType());
        assertEquals(ExpressOrder.EXPRESS_FEE, order.typeSpecificSurcharge());
        assertEquals(order.getSubtotal().add(order.getDeliveryFee()).add(ExpressOrder.EXPRESS_FEE), order.getTotal());
    }

    @Test
    void scheduledOrdersRequireFutureTimeUsingClock() {
        OrderRequest past = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.SCHEDULED,
                TestFixtures.NOW.minusHours(1));
        past.addItem("m1", 1);
        assertThrows(InvalidOrderException.class, () -> orderService.placeOrder(past));

        OrderRequest future = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.SCHEDULED,
                TestFixtures.NOW.plusHours(2));
        future.addItem("m1", 1);
        Order scheduled = orderService.placeOrder(future);
        assertEquals(OrderType.SCHEDULED, scheduled.getType());
    }

    @Test
    void electricVehicleRequiresSufficientRange() {
        fixtures.drivers.save(new ElectricVehicleDriver("ev", "Eve", fixtures.restaurantAddress, 0.01));
        Order order = placeStandard();
        DeliveryAssignmentService assignment = fixtures.assignmentService(notifications);
        assertThrows(DriverAssignmentException.class, () -> assignment.assignDriver(order.getId()));
    }

    @Test
    void carIsRequiredForLargeOrders() {
        fixtures.drivers.save(new BicycleDriver("bike", "Bike", fixtures.restaurantAddress));
        fixtures.drivers.save(new MotorcycleDriver("moto", "Moto", fixtures.restaurantAddress));
        OrderRequest large = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        large.addItem("m1", 8);
        Order order = orderService.placeOrder(large);
        DeliveryAssignmentService assignment = fixtures.assignmentService(notifications);
        assertThrows(DriverAssignmentException.class, () -> assignment.assignDriver(order.getId()));

        fixtures.drivers.save(new CarDriver("car", "Cara", fixtures.restaurantAddress));
        assertEquals("car", assignment.assignDriver(order.getId()).getId());
    }

    @Test
    void calculatorUsesBasePlusPerKilometer() {
        DeliveryCostCalculator calc = new DeliveryCostCalculator();
        assertEquals(new BigDecimal("2.00"), calc.calculate(0));
        assertEquals(new BigDecimal("9.50"), calc.calculate(10));
    }

    @Test
    void clockIsConsultedForScheduledOrders() {
        when(clock.now()).thenReturn(LocalDateTime.of(2026, 1, 1, 8, 0));
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.SCHEDULED,
                LocalDateTime.of(2026, 1, 1, 9, 0));
        request.addItem("m1", 1);

        Order order = orderService.placeOrder(request);

        assertEquals(OrderType.SCHEDULED, order.getType());
        org.mockito.Mockito.verify(clock, org.mockito.Mockito.atLeastOnce()).now();
    }

    private Order placeStandard() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        return orderService.placeOrder(request);
    }
}
