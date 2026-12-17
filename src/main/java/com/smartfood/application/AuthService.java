package com.smartfood.application;

import java.util.UUID;

import com.smartfood.domain.common.Address;
import com.smartfood.domain.exception.AuthenticationException;
import com.smartfood.domain.user.Customer;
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

    /**
     * Creates and stores a new customer account.
     *
     * @throws AuthenticationException when a field is blank or the username is already taken
     */
    public Customer registerCustomer(String username, String password, String displayName, String email,
                                     Address defaultAddress) {
        if (isBlank(username) || isBlank(password) || isBlank(displayName)) {
            throw new AuthenticationException("Username, password and name are required");
        }
        if (userRepository.findByUsername(username.trim()) != null) {
            throw new AuthenticationException("Username is already taken");
        }
        if (isBlank(email)) {
            throw new AuthenticationException("E-mail is required");
        }
        String normalizedEmail = email.trim();
<<<<<<< Updated upstream
        if (!normalizedEmail.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
=======
        if (!isValidEmail(normalizedEmail)) {
>>>>>>> Stashed changes
            throw new AuthenticationException("Enter a valid e-mail address");
        }
        Customer customer = new Customer(UUID.randomUUID().toString(), username.trim(), User.hashPassword(password),
                displayName.trim(), normalizedEmail, defaultAddress);
        userRepository.save(customer);
        return customer;
    }

    private static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }
<<<<<<< Updated upstream
=======

    private static boolean isValidEmail(String value) {
        int at = value.indexOf('@');
        int lastDot = value.lastIndexOf('.');
        return at > 0 && at == value.lastIndexOf('@') && lastDot > at + 1 && lastDot < value.length() - 1
                && value.chars().noneMatch(Character::isWhitespace);
    }
>>>>>>> Stashed changes
}
