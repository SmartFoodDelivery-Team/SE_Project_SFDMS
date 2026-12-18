package com.smartfood.application.notification;

import java.util.Properties;
import java.util.Map;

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
    private final boolean useSsl;
    private final boolean useStartTls;

    /**
     * @param host     SMTP server host name
     * @param port     SMTP port (587 for STARTTLS, 465 for SSL)
     * @param username account used to authenticate
     * @param password account password or application password
     * @param from     sender address shown to the recipient
     */
    public SmtpEmailSender(String host, int port, String username, String password, String from) {
        this(host, port, username, password, from, port == 465, port != 465);
    }

    SmtpEmailSender(String host, int port, String username, String password, String from,
                    boolean useSsl, boolean useStartTls) {
        if (host == null || host.trim().isEmpty()) {
            throw new IllegalArgumentException("SMTP host is required");
        }
        if (port < 1 || port > 65535) {
            throw new IllegalArgumentException("SMTP port must be between 1 and 65535");
        }
        if (username == null || username.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalArgumentException("SMTP username and password are required");
        }
        if (from == null || from.trim().isEmpty()) {
            throw new IllegalArgumentException("Sender e-mail address is required");
        }
        this.host = host.trim();
        this.port = port;
        this.username = username.trim();
        this.password = password;
        this.from = from.trim();
        this.useSsl = useSsl;
        this.useStartTls = useStartTls;
    }

    /**
     * Builds a sender from environment variables.
     *
     * @return a configured sender, or {@code null} when {@code SMTP_HOST} is not set
     */
    public static SmtpEmailSender fromEnvironment() {
        return fromEnvironment(System.getenv());
    }

    static SmtpEmailSender fromEnvironment(Map<String, String> environment) {
        String host = environment.get("SMTP_HOST");
        if (host == null || host.trim().isEmpty()) {
            return null;
        }
        String user = environment.get("SMTP_USER");
        String password = environment.get("SMTP_PASSWORD");
        String from = environment.get("SMTP_FROM");
        if (user == null || user.trim().isEmpty() || password == null || password.isEmpty()) {
            throw new IllegalStateException("SMTP_USER and SMTP_PASSWORD must be set when SMTP_HOST is configured");
        }
        if (from == null || from.trim().isEmpty()) {
            from = user;
        }
        try {
            String portText = environment.get("SMTP_PORT");
            int port = portText == null || portText.trim().isEmpty() ? 587 : Integer.parseInt(portText.trim());
            return new SmtpEmailSender(host.trim(), port, user, password, from);
        } catch (NumberFormatException ex) {
            throw new IllegalStateException("SMTP_PORT must be a number (usually 587 or 465)", ex);
        }
    }

    @Override
    public void send(String to, String subject, String body) {
        Session session = Session.getInstance(connectionProperties(), new Authenticator() {
            @Override
            protected PasswordAuthentication getPasswordAuthentication() {
                return new PasswordAuthentication(username, password);
            }
        });
        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(from, true));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(to, true));
            message.setSubject(subject, "UTF-8");
            message.setText(body, "UTF-8");
            Transport.send(message);
        } catch (MessagingException ex) {
            throw new RuntimeException("Failed to send e-mail to " + to + ": " + ex.getMessage(), ex);
        }
    }

    Properties connectionProperties() {
        Properties props = new Properties();
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", String.valueOf(port));
        props.put("mail.smtp.auth", "true");
        if (useSsl) {
            props.put("mail.smtp.ssl.enable", "true");
            props.put("mail.smtp.ssl.checkserveridentity", "true");
        } else if (useStartTls) {
            props.put("mail.smtp.starttls.enable", "true");
            props.put("mail.smtp.starttls.required", "true");
        }
        props.put("mail.smtp.connectiontimeout", "10000");
        props.put("mail.smtp.timeout", "10000");
        props.put("mail.smtp.writetimeout", "10000");
        return props;
    }
}
