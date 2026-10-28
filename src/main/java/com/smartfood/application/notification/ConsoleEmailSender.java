package com.smartfood.application.notification;

/** Simulated e-mail transport that prints the message instead of sending it. */
public class ConsoleEmailSender implements EmailSender {
    @Override
    public void send(String to, String subject, String body) {
        System.out.println("[EMAIL to=" + to + "] " + subject + " | " + body);
    }
}
