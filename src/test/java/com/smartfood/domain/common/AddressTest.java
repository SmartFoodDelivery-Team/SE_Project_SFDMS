package com.smartfood.domain.common;

import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class AddressTest {
    private final Address tlv = new Address("1 Main St", "Tel Aviv", 32.0853, 34.7818);

    @Test
    void validAddressIsAccepted() {
        assertTrue(tlv.isValid());
    }

    @Test
    void blankStreetOrCityIsInvalid() {
        assertFalse(new Address(" ", "Tel Aviv", 32.0, 34.0).isValid());
        assertFalse(new Address("1 Main St", " ", 32.0, 34.0).isValid());
    }

    @Test // (تحقق) بيفترض إنه isValid بيفحص نطاق الإحداثيات
    void outOfRangeCoordinatesAreInvalid() {
        assertFalse(new Address("1 Main St", "Tel Aviv", 200, 34.0).isValid());
        assertFalse(new Address("1 Main St", "Tel Aviv", 32.0, 400).isValid());
    }

    @Test
    void distanceToSelfIsZero() {
        assertEquals(0.0, GeoUtils.distanceKm(tlv, tlv), 0.0001);
    }

    @Test
    void distanceBetweenCitiesIsReasonable() {
        Address haifa = new Address("99 Remote Rd", "Haifa", 32.7940, 34.9896);
        double d = GeoUtils.distanceKm(tlv, haifa);
        assertTrue(d > 50 && d < 120);
    }
}