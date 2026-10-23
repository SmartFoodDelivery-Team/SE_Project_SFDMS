package com.smartfood.application.strategy.pricing;

import java.math.BigDecimal;

public class NormalPricingStrategy implements PricingStrategy {
    @Override
    public String name() {
        return "NORMAL";
    }

    @Override
    public BigDecimal price(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal typeSurcharge) {
        return subtotal.add(deliveryFee).add(typeSurcharge);
    }
}
