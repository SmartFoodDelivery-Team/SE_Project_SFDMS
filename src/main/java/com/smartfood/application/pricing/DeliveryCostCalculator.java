package com.smartfood.application.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

public class DeliveryCostCalculator {
    public static final BigDecimal BASE_FEE = new BigDecimal("2.00");
    public static final BigDecimal PER_KM = new BigDecimal("0.75");

    public BigDecimal calculate(double distanceKm) {
        if (distanceKm < 0) {
            distanceKm = 0;
        }
        BigDecimal distanceFee = PER_KM.multiply(BigDecimal.valueOf(distanceKm));
        return BASE_FEE.add(distanceFee).setScale(2, RoundingMode.HALF_UP);
    }
}
