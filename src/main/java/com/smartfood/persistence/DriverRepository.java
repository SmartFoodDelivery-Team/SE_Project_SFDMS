package com.smartfood.persistence;

import java.util.List;

import com.smartfood.domain.driver.Driver;

public interface DriverRepository {
    void save(Driver driver);

    Driver findById(String id);

    List<Driver> findAll();
}
