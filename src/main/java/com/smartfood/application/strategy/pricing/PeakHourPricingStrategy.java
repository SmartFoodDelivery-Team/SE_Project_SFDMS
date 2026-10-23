package com.smartfood.application.strategy.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PeakHourPricingStrategy implements PricingStrategy {
    public static final BigDecimal MULTIPLIER = new BigDecimal("1.20");

    @Override
    public String name() {
        return "PEAK_HOUR";
    }

    @Override
    public BigDecimal price(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal typeSurcharge) {
        BigDecimal peakedSubtotal = subtotal.multiply(MULTIPLIER).setScale(2, RoundingMode.HALF_UP);
        return peakedSubtotal.add(deliveryFee).add(typeSurcharge);
    }
}
