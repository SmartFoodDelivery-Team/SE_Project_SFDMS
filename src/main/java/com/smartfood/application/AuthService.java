package com.smartfood.application;

import com.smartfood.domain.exception.AuthenticationException;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.UserRepository;

public class AuthService {
    private final UserRepository userRepository;

    public AuthService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public User login(String username, String password) {
        User user = userRepository.findByUsername(username);
        if (user == null || !user.credentialsMatch(username, password)) {
            throw new AuthenticationException("Invalid username or password");
        }
        return user;
    }
}
