package com.smartfood.application.payment;

import java.math.BigDecimal;

import com.smartfood.domain.payment.PaymentMethod;

public interface PaymentGateway {
    boolean charge(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered);
}
