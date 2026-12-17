package com.smartfood.presentation.fx;

import java.time.LocalDateTime;

import com.smartfood.application.notification.NotificationService;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

/**
 * {@link NotificationService} channel that feeds the in-app notification centre.
 * <p>
 * Every notification the domain observers emit is captured as a {@link Notice}; the UI filters the list by
 * recipient. The list is always modified on the JavaFX application thread.
 * </p>
 */
public class FxNotificationService implements NotificationService {

    /** Who a notice is addressed to. */
    public enum Audience { CUSTOMER, RESTAURANT, DRIVER }

    /** One captured notification. */
    public static final class Notice {
        private final Audience audience;
        private final String recipientId;
        private final String message;
        private final LocalDateTime time;

        Notice(Audience audience, String recipientId, String message, LocalDateTime time) {
            this.audience = audience;
            this.recipientId = recipientId;
            this.message = message;
            this.time = time;
        }

        public Audience getAudience() {
            return audience;
        }

        public String getRecipientId() {
            return recipientId;
        }

        public String getMessage() {
            return message;
        }

        public LocalDateTime getTime() {
            return time;
        }
    }

    private final ObservableList<Notice> notices = FXCollections.observableArrayList();

    public ObservableList<Notice> getNotices() {
        return notices;
    }

    @Override
    public void notifyCustomer(String customerId, String message) {
        publish(Audience.CUSTOMER, customerId, message);
    }

    @Override
    public void notifyRestaurant(String restaurantId, String message) {
        publish(Audience.RESTAURANT, restaurantId, message);
    }

    @Override
    public void notifyDriver(String driverId, String message) {
        publish(Audience.DRIVER, driverId, message);
    }

    private void publish(Audience audience, String recipientId, String message) {
        Notice notice = new Notice(audience, recipientId, message, LocalDateTime.now());
        if (Platform.isFxApplicationThread()) {
            notices.add(0, notice);
            return;
        }
        try {
            Platform.runLater(() -> notices.add(0, notice));
        } catch (IllegalStateException toolkitNotRunning) {
            // No JavaFX toolkit (e.g. in unit tests): nothing is rendering the list, so add directly.
            notices.add(0, notice);
        }
    }
}
