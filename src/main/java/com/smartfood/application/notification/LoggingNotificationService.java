package com.smartfood.application.notification;

public class LoggingNotificationService implements NotificationService {
    @Override
    public void notifyCustomer(String customerId, String message) {
        System.out.println("[CUSTOMER " + customerId + "] " + message);
    }

    @Override
    public void notifyRestaurant(String restaurantId, String message) {
        System.out.println("[RESTAURANT " + restaurantId + "] " + message);
    }

    @Override
    public void notifyDriver(String driverId, String message) {
        System.out.println("[DRIVER " + driverId + "] " + message);
    }
}
