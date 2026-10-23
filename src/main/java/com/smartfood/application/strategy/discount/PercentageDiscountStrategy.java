package com.smartfood.application.strategy.discount;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class PercentageDiscountStrategy implements DiscountStrategy {
    private final BigDecimal discountPercent;

    public PercentageDiscountStrategy(BigDecimal discountPercent) {
        this.discountPercent = discountPercent;
    }

    @Override
    public BigDecimal apply(BigDecimal subtotal) {
        BigDecimal discount = subtotal.multiply(discountPercent).setScale(2, RoundingMode.HALF_UP);
        BigDecimal discounted = subtotal.subtract(discount);
        if (discounted.compareTo(BigDecimal.ZERO) < 0) {
            return BigDecimal.ZERO;
        }
        return discounted;
    }
}
