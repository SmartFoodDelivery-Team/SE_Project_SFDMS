package com.smartfood.application;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartfood.domain.exception.AuthenticationException;
import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.Role;
import com.smartfood.domain.user.User;
import com.smartfood.support.TestFixtures;

class AuthServiceRegistrationTest {
    private TestFixtures fixtures;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        fixtures = new TestFixtures();
        auth = new AuthService(fixtures.users);
    }

    @Test
    void registeredCustomerCanLogInImmediately() {
        Customer created = auth.registerCustomer("  dina ", "pw123", " Dina Haddad ", "dina@example.com",
                fixtures.nearbyAddress);

        User loggedIn = auth.login("dina", "pw123");
        assertEquals(created.getId(), loggedIn.getId());
        assertEquals(Role.CUSTOMER, loggedIn.getRole());
        assertEquals("Dina Haddad", created.getDisplayName());
        assertEquals(fixtures.nearbyAddress, created.getDefaultAddress());
    }

    @Test
    void duplicateUsernamesAreRejected() {
        AuthenticationException ex = assertThrows(AuthenticationException.class,
                () -> auth.registerCustomer("alice", "x", "Another Alice", "", fixtures.nearbyAddress));
        assertTrue(ex.getMessage().contains("already taken"));
    }

    @Test
    void blankRequiredFieldsAreRejected() {
        assertThrows(AuthenticationException.class,
                () -> auth.registerCustomer(" ", "pw", "Name", "", fixtures.nearbyAddress));
        assertThrows(AuthenticationException.class,
                () -> auth.registerCustomer("user", "", "Name", "", fixtures.nearbyAddress));
        assertThrows(AuthenticationException.class,
                () -> auth.registerCustomer("user", "pw", null, "", fixtures.nearbyAddress));
        assertThrows(AuthenticationException.class,
                () -> auth.registerCustomer("user", "pw", "Name", "not-an-email", fixtures.nearbyAddress));
    }
}
