package com.smartfood.application.notification;

import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/**
 * {@link EmailSender} that delivers real e-mail through an SMTP server.
 * <p>
 * Credentials are never stored in the source code. {@link #fromEnvironment()}
 * reads them from the environment variables {@code SMTP_HOST}, {@code SMTP_PORT}
 * (default 587), {@code SMTP_USER}, {@code SMTP_PASSWORD} and {@code SMTP_FROM}
 * (defaults to the user name).
 * </p>
 */
public class SmtpEmailSender implements EmailSender {
    private final String host;
    private final int port;
    private final String username;
    private final String password;
    private final String from;

    /**
     * @param host     SMTP server host name
     * @param port     SMTP port (587 for STARTTLS, 465 for SSL)
     * @param username account used to authenticate
     * @param password account password or application password
     * @param from     sender address shown to the recipient
     */
    public SmtpEmailSender(String host, int port, String username, String password, String from) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        this.from = from;
    }

    /**
     * Builds a sender from environment variables.
     *
     * @return a configured sender, or {@code null} when {@code SMTP_HOST} is not set
     */
    public static SmtpEmailSender fromEnvironment() {
        String host = System.getenv("SMTP_HOST");
        if (host == null || host.trim().isEmpty()) {
            return null;
        }
        String portText = System.getenv("SMTP_PORT");
        int port = portText == null || portText.trim().isEmpty() ? 587 : Integer.parseInt(portText.trim());
        String user = System.getenv("SMTP_USER");
        String password = System.getenv("SMTP_PASSWORD");
        String from = System.getenv("SMTP_FROM");
        if (from == null || from.trim().isEmpty()) {
            from = user;
        }
        return new SmtpEmailSender(host.trim(), port, user, password, from);
    }

    @Override
    public void send(String to, String subject, String body) {
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", String.valueOf(port));
        props.put("mail.smtp.auth", "true");
        if (port == 465) {
            props.put("mail.smtp.ssl.enable", "true");
        } else {
            props.put("mail.smtp.starttls.enable", "true");
        }
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");

        Session session = Session.getInstance(props, new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, false));
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message);
        } catch (MessagingException ex) {
            throw new RuntimeException("Failed to send e-mail to " + to + ": " + ex.getMessage(), ex);
        }
    }
}
