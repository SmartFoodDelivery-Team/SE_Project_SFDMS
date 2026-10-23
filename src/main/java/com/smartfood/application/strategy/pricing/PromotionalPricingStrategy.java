package com.smartfood.application.strategy.pricing;

import java.math.BigDecimal;

import com.smartfood.application.strategy.discount.DiscountStrategy;
import com.smartfood.application.strategy.discount.PercentageDiscountStrategy;

public class PromotionalPricingStrategy implements PricingStrategy {
    private final DiscountStrategy discountStrategy;

    public PromotionalPricingStrategy(BigDecimal discountPercent) {
        this.discountStrategy = new PercentageDiscountStrategy(discountPercent);
    }

    public PromotionalPricingStrategy(DiscountStrategy discountStrategy) {
        this.discountStrategy = discountStrategy;
    }

    @Override
    public String name() {
        return "PROMOTIONAL";
    }

    @Override
    public BigDecimal price(BigDecimal subtotal, BigDecimal deliveryFee, BigDecimal typeSurcharge) {
        return discountStrategy.apply(subtotal).add(deliveryFee).add(typeSurcharge);
    }
}
