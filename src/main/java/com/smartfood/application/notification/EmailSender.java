package com.smartfood.application.notification;

/**
 * Abstraction over the transport used to deliver e-mail messages.
 * Implementations may talk to a real SMTP server or simulate sending.
 */
public interface EmailSender {
    /**
     * Sends a plain-text e-mail.
     *
     * @param to      recipient address
     * @param subject message subject
     * @param body    message body
     * @throws RuntimeException if the message could not be delivered
     */
    void send(String to, String subject, String body);
}
