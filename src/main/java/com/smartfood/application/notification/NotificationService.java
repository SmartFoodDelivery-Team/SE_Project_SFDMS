package com.smartfood.application.notification;

public interface NotificationService {
    void notifyCustomer(String customerId, String message);

    void notifyRestaurant(String restaurantId, String message);

    void notifyDriver(String driverId, String message);
}
