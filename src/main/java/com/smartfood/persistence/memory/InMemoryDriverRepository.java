package com.smartfood.persistence.memory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import com.smartfood.domain.driver.Driver;
import com.smartfood.persistence.DriverRepository;

public class InMemoryDriverRepository implements DriverRepository {
    private final ConcurrentHashMap<String, Driver> byId = new ConcurrentHashMap<String, Driver>();

    @Override
    public void save(Driver driver) {
        byId.put(driver.getId(), driver);
    }

    @Override
    public Driver findById(String id) {
        return byId.get(id);
    }

    @Override
    public List<Driver> findAll() {
        return new ArrayList<Driver>(byId.values());
    }
}
