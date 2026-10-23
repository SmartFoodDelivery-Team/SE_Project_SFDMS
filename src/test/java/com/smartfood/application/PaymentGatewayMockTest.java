package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.payment.PaymentGateway;
import com.smartfood.domain.exception.PaymentException;
import com.smartfood.domain.order.Order;
import com.smartfood.domain.order.OrderType;
import com.smartfood.domain.payment.Payment;
import com.smartfood.domain.payment.PaymentMethod;
import com.smartfood.domain.payment.PaymentStatus;
import com.smartfood.domain.time.ClockService;
import com.smartfood.support.TestFixtures;

@ExtendWith(MockitoExtension.class)
class PaymentGatewayMockTest {
    @Mock
    private ClockService clock;
    @Mock
    private NotificationService notifications;
    @Mock
    private PaymentGateway paymentGateway;

    private TestFixtures fixtures;
    private OrderService orderService;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures();
        when(clock.now()).thenReturn(TestFixtures.NOW);
        orderService = fixtures.orderService(clock, notifications);
    }

    @Test
    void mockGatewaySuccessRecordsPaymentStatus() {
        Order order = place();
        when(paymentGateway.charge(eq(PaymentMethod.CASH), eq(order.getTotal()), any(BigDecimal.class)))
                .thenReturn(true);
        PaymentService payments = new PaymentService(fixtures.orders, paymentGateway);
        Payment payment = payments.processCashPayment(order.getId(), order.getTotal());
        assertEquals(PaymentStatus.SUCCESS, payment.getStatus());
    }

    @Test
    void mockGatewayFailureRejectsPayment() {
        Order order = place();
        when(paymentGateway.charge(eq(PaymentMethod.CASH), eq(order.getTotal()), any(BigDecimal.class)))
                .thenReturn(false);
        PaymentService payments = new PaymentService(fixtures.orders, paymentGateway);
        assertThrows(PaymentException.class, () -> payments.processCashPayment(order.getId(), BigDecimal.ZERO));
    }

    private Order place() {
        OrderRequest request = new OrderRequest("c1", "r1", fixtures.nearbyAddress, OrderType.STANDARD, null);
        request.addItem("m1", 1);
        return orderService.placeOrder(request);
    }
}
