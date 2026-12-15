package com.smartfood.application;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.smartfood.application.notification.EmailNotificationService;
import com.smartfood.application.notification.EmailSender;
import com.smartfood.domain.user.Customer;
import com.smartfood.persistence.UserRepository;

class EmailNotificationServiceTest {
    private UserRepository users;
    private EmailSender sender;
    private EmailNotificationService service;

    @BeforeEach
    void setUp() {
        users = mock(UserRepository.class);
        sender = mock(EmailSender.class);
        service = new EmailNotificationService(users, sender);
    }

    @Test
    void sendsEmailToCustomerAddress() {
        Customer customer = mock(Customer.class);
        when(customer.getEmail()).thenReturn("alice@example.com");
        when(users.findById("c1")).thenReturn(customer);

        service.notifyCustomer("c1", "Order delivered");

        verify(sender).send("alice@example.com", "Smart Food Delivery - order update", "Order delivered");
    }

    @Test
    void doesNothingWhenCustomerUnknown() {
        when(users.findById("x")).thenReturn(null);

        service.notifyCustomer("x", "hello");

        verify(sender, never()).send(anyString(), anyString(), anyString());
    }
	  @Test
    void doesNotThrowWhenTransportFails() {
        Customer customer = mock(Customer.class);
        when(customer.getEmail()).thenReturn("alice@example.com");
        when(users.findById("c1")).thenReturn(customer);
        org.mockito.Mockito.doThrow(new RuntimeException("smtp down"))
                .when(sender).send(anyString(), anyString(), anyString());

        org.junit.jupiter.api.Assertions.assertDoesNotThrow(() -> service.notifyCustomer("c1", "msg"));
        org.mockito.Mockito.verify(sender).send(anyString(), anyString(), anyString());
    }

}
