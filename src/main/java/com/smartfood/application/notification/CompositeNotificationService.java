package com.smartfood.application.notification;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Fans every notification out to several {@link NotificationService} channels. */
public class CompositeNotificationService implements NotificationService {
    private final List<NotificationService> channels;

    public CompositeNotificationService(NotificationService... channels) {
        this.channels = new ArrayList<NotificationService>(Arrays.asList(channels));
    }

    @Override
    public void notifyCustomer(String customerId, String message) {
        for (NotificationService channel : channels) {
            channel.notifyCustomer(customerId, message);
        }
    }

    @Override
    public void notifyRestaurant(String restaurantId, String message) {
        for (NotificationService channel : channels) {
            channel.notifyRestaurant(restaurantId, message);
        }
    }

    @Override
    public void notifyDriver(String driverId, String message) {
        for (NotificationService channel : channels) {
            channel.notifyDriver(driverId, message);
        }
    }
}
