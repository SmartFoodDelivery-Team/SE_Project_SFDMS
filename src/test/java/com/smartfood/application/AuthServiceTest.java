package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartfood.domain.exception.AuthenticationException;
import com.smartfood.domain.user.Role;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.memory.InMemoryUserRepository;

class AuthServiceTest {
    private AuthService auth;

    @BeforeEach
    void setUp() {
        InMemoryUserRepository users = new InMemoryUserRepository();

        users.save(new User("c1", "alice", "secret", Role.CUSTOMER));
        users.save(new User("mgr1", "bob", "manager", Role.MANAGER));

        auth = new AuthService(users);
    }

    @Test
    void validCustomerCredentialsSucceed() {
        User user = auth.login("alice", "secret");
        assertEquals("alice", user.getUsername());
        assertEquals(Role.CUSTOMER, user.getRole());
    }

    @Test
    void validManagerCredentialsSucceed() {
        User user = auth.login("bob", "manager");
        assertEquals(Role.MANAGER, user.getRole());
    }

    @Test
    void invalidPasswordReturnsError() {
        AuthenticationException ex = assertThrows(
                AuthenticationException.class,
                () -> auth.login("alice", "wrong"));

        assertEquals("Invalid username or password", ex.getMessage());
    }

    @Test
    void unknownUserReturnsError() {
        AuthenticationException ex = assertThrows(
                AuthenticationException.class,
                () -> auth.login("nobody", "secret"));

        assertEquals("Invalid username or password", ex.getMessage());
    }
}