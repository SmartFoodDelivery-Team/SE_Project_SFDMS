package com.smartfood.application.strategy.pricing;

import java.math.BigDecimal;

public class ExpressDeliveryPricingStrategy implements PricingStrategy {
    public static final BigDecimal EXPRESS_SURCHARGE = new BigDecimal("3.00");

    @Override
    public String name() {
        return "EXPRESS_DELIVERY";
    }

    @Override
    public BigDecimal price(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal typeSurcharge) {
        // Charge the express fee once: an ExpressOrder already carries its own surcharge.
        BigDecimal expressFee = typeSurcharge.signum() > 0 ? typeSurcharge : EXPRESS_SURCHARGE;
        return subtotal.add(deliveryFee).add(expressFee);
    }
}
