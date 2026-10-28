package com.smartfood.application.notification;

import com.smartfood.domain.user.Customer;
import com.smartfood.domain.user.User;
import com.smartfood.persistence.UserRepository;

/**
 * {@link NotificationService} that e-mails customers about their orders.
 * Restaurants and drivers have no e-mail address in the domain model, so
 * their notifications are ignored by this implementation.
 */
public class EmailNotificationService implements NotificationService {
    private static final String SUBJECT = "Smart Food Delivery - order update";

    private final UserRepository userRepository;
    private final EmailSender emailSender;

    public EmailNotificationService(UserRepository userRepository, EmailSender emailSender) {
        this.userRepository = userRepository;
        this.emailSender = emailSender;
    }

    @Override
    public void notifyCustomer(String customerId, String message) {
        User user = userRepository.findById(customerId);
        if (!(user instanceof Customer)) {
            return;
        }
        String email = ((Customer) user).getEmail();
        if (email == null || email.trim().isEmpty()) {
            return;
        }
        try {
            emailSender.send(email, SUBJECT, message);
        } catch (RuntimeException ex) {
            // A failed e-mail must never break the order flow.
            System.err.println("E-mail delivery failed for " + email + ": " + ex.getMessage());
        }
    }

    @Override
    public void notifyRestaurant(String restaurantId, String message) {
        // No e-mail address is stored for restaurants.
    }

    @Override
    public void notifyDriver(String driverId, String message) {
        // No e-mail address is stored for drivers.
    }
}
