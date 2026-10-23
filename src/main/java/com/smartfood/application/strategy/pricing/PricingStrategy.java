package com.smartfood.application.strategy.pricing;

import java.math.BigDecimal;

public interface PricingStrategy {
    String name();

    BigDecimal price(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal typeSurcharge);
}
