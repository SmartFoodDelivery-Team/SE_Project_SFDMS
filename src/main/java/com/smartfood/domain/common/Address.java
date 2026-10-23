package com.smartfood.domain.common;

import java.util.Objects;

public class Address {
    private final String street;
    private final String city;
    private final double latitude;
    private final double longitude;

    public Address(String street, String city, double latitude, double longitude) {
        this.street = street;
        this.city = city;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    public boolean isValid() {
        return street != null && !street.trim().isEmpty()
                && city != null && !city.trim().isEmpty()
                && latitude >= -90 && latitude <= 90
                && longitude >= -180 && longitude <= 180;
    }

    public String getStreet() {
        return street;
    }

    public String getCity() {
        return city;
    }

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Address)) {
            return false;
        }
        Address address = (Address) o;
        return Double.compare(address.latitude, latitude) == 0
                && Double.compare(address.longitude, longitude) == 0
                && Objects.equals(street, address.street)
                && Objects.equals(city, address.city);
    }

    @Override
    public int hashCode() {
        return Objects.hash(street, city, latitude, longitude);
    }
}
