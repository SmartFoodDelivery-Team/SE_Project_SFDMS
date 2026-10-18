package com.smartfood.persistence.memory;

import java.util.concurrent.ConcurrentHashMap;

import com.smartfood.domain.user.User;
import com.smartfood.persistence.UserRepository;

public class InMemoryUserRepository implements UserRepository {
    private final ConcurrentHashMap<String, User> byId = new ConcurrentHashMap<String, User>();
    private final ConcurrentHashMap<String, User> byUsername = new ConcurrentHashMap<String, User>();

    @Override
    public void save(User user) {
        byId.put(user.getId(), user);
        byUsername.put(user.getUsername(), user);
    }

    @Override
    public User findByUsername(String username) {
        return byUsername.get(username);
    }

    @Override
    public User findById(String id) {
        return byId.get(id);
    }
}
