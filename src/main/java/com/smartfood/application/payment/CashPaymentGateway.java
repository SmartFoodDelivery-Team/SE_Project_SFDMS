package com.smartfood.application.payment;

import java.math.BigDecimal;

import com.smartfood.domain.payment.PaymentMethod;

public class CashPaymentGateway implements PaymentGateway {
    @Override
    public boolean charge(PaymentMethod method, BigDecimal amountDue, BigDecimal amountTendered) {
        if (method != PaymentMethod.CASH || amountTendered == null || amountDue == null) {
            return false;
        }
        return amountTendered.compareTo(amountDue) >= 0;
    }
}
