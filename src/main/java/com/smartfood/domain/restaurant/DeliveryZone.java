package com.smartfood.domain.restaurant;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.common.GeoUtils;

public class DeliveryZone {
    private final Address center;
    private final double radiusKm;

    public DeliveryZone(Address center, double radiusKm) {
        this.center = center;
        this.radiusKm = radiusKm;
    }

    public boolean covers(Address deliveryAddress) {
        return GeoUtils.distanceKm(center, deliveryAddress) <= radiusKm;
    }

    public Address getCenter() {
        return center;
    }

    public double getRadiusKm() {
        return radiusKm;
    }
}
