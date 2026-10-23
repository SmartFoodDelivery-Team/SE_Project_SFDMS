package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.*;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

import com.smartfood.application.notification.LoggingNotificationService;
import com.smartfood.application.notification.NotificationService;
import com.smartfood.application.payment.CashPaymentGateway;
import com.smartfood.application.time.SystemClockService;
import com.smartfood.domain.payment.PaymentMethod;

class InfrastructureTest {
    @Test
    void systemClockReturnsCurrentTime() {
        assertNotNull(new SystemClockService().now());
    }

    @Test
    void loggingNotificationsDoNotThrow() {
        NotificationService n = new LoggingNotificationService();
        assertDoesNotThrow(() -> n.notifyCustomer("c1", "hello"));
        assertDoesNotThrow(() -> n.notifyRestaurant("r1", "hello"));
    }
    @Test
    void cashGatewayAcceptsExactAndRejectsShortAmount() {
        CashPaymentGateway gw = new CashPaymentGateway();
        BigDecimal total = new BigDecimal("20.00");
        assertTrue(gw.charge(PaymentMethod.CASH, total, total));
        assertFalse(gw.charge(PaymentMethod.CASH, total, new BigDecimal("19.00")));
    }
}