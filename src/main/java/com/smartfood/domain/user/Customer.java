package com.smartfood.domain.user;

import com.smartfood.domain.common.Address;

public class Customer extends User {
    private final String displayName;
    private final String email;
    private Address defaultAddress;

    public Customer(String id, String username, String password, String displayName, String email,
                    Address defaultAddress) {
        super(id, username, password, Role.CUSTOMER);
        this.displayName = displayName;
        this.email = email;
        this.defaultAddress = defaultAddress;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getEmail() {
        return email;
    }

    public Address getDefaultAddress() {
        return defaultAddress;
    }

    public void setDefaultAddress(Address defaultAddress) {
        this.defaultAddress = defaultAddress;
    }
}
