package com.smartfood.application.notification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

class SmtpEmailSenderTest {
    @Test
    void sendsAuthenticatedMessageThroughSmtp() throws Exception {
        try (FakeSmtpServer smtp = new FakeSmtpServer()) {
            smtp.start();
            SmtpEmailSender sender = new SmtpEmailSender("127.0.0.1", smtp.port(), "sender@example.test",
                    "app-password", "sender@example.test", false, false);

            sender.send("customer@example.test", "Account ready", "Welcome to Smart Food Delivery");
            smtp.await();

            assertEquals(Base64.getEncoder().encodeToString("sender@example.test".getBytes(StandardCharsets.UTF_8)),
                    smtp.username);
            assertEquals(Base64.getEncoder().encodeToString("app-password".getBytes(StandardCharsets.UTF_8)),
                    smtp.password);
            assertTrue(smtp.message.contains("Subject: Account ready"));
            assertTrue(smtp.message.contains("To: customer@example.test"));
            assertTrue(smtp.message.contains("Welcome to Smart Food Delivery"));
        }
    }

    @Test
    void rejectsInvalidRecipientAddress() {
        SmtpEmailSender sender = new SmtpEmailSender("localhost", 2525, "sender@example.test", "secret",
                "sender@example.test", false, false);

        assertThrows(RuntimeException.class, () -> sender.send("not-an-email", "subject", "body"));
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class,
                () -> new SmtpEmailSender(" ", 587, "sender@example.test", "secret", "sender@example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> new SmtpEmailSender("smtp.example.test", 0, "sender@example.test", "secret", "sender@example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> new SmtpEmailSender("smtp.example.test", 587, " ", "secret", "sender@example.test"));
        assertThrows(IllegalArgumentException.class,
                () -> new SmtpEmailSender("smtp.example.test", 587, "sender@example.test", "secret", " "));
        assertThrows(IllegalArgumentException.class,
                () -> new SmtpEmailSender("smtp.example.test", 587, "sender@example.test", "secret", null));
    }

    @Test
    void readsSmtpSettingsAndUsesSecureDefaults() {
        assertEquals(null, SmtpEmailSender.fromEnvironment(new HashMap<String, String>()));
        Map<String, String> env = new HashMap<String, String>();
        env.put("SMTP_HOST", "smtp.example.test");
        env.put("SMTP_USER", "sender@example.test");
        env.put("SMTP_PASSWORD", "application-password");
        SmtpEmailSender defaults = SmtpEmailSender.fromEnvironment(env);
        assertEquals("587", defaults.connectionProperties().getProperty("mail.smtp.port"));
        assertEquals("true", defaults.connectionProperties().getProperty("mail.smtp.starttls.required"));
        assertEquals(null, defaults.connectionProperties().getProperty("mail.smtp.ssl.enable"));

        env.put("SMTP_PORT", "465");
        env.put("SMTP_FROM", "mailbox@example.test");
        SmtpEmailSender ssl = SmtpEmailSender.fromEnvironment(env);
        Properties sslProperties = ssl.connectionProperties();
        assertEquals("true", sslProperties.getProperty("mail.smtp.ssl.enable"));
        assertEquals("true", sslProperties.getProperty("mail.smtp.ssl.checkserveridentity"));
        assertEquals("mailbox@example.test", env.get("SMTP_FROM"));
    }

    @Test
    void reportsIncompleteOrMalformedEnvironmentConfiguration() {
        Map<String, String> env = new HashMap<String, String>();
        env.put("SMTP_HOST", "smtp.example.test");
        assertThrows(IllegalStateException.class, () -> SmtpEmailSender.fromEnvironment(env));
        env.put("SMTP_USER", "sender@example.test");
        env.put("SMTP_PASSWORD", "application-password");
        env.put("SMTP_PORT", "not-a-port");
        assertThrows(IllegalStateException.class, () -> SmtpEmailSender.fromEnvironment(env));
    }

    private static final class FakeSmtpServer implements AutoCloseable {
        private final ServerSocket listener;
        private Thread worker;
        private volatile String username;
        private volatile String password;
        private volatile String message = "";
        private volatile Throwable failure;

        FakeSmtpServer() throws IOException {
            listener = new ServerSocket(0, 1, java.net.InetAddress.getByName("127.0.0.1"));
        }

        int port() {
            return listener.getLocalPort();
        }

        void start() {
            worker = new Thread(this::serve, "fake-smtp-server");
            worker.setDaemon(true);
            worker.start();
        }

        void await() throws Exception {
            worker.join(TimeUnit.SECONDS.toMillis(5));
            if (worker.isAlive()) {
                throw new AssertionError("SMTP client did not finish its session");
            }
            if (failure != null) {
                throw new AssertionError("Fake SMTP server failed", failure);
            }
        }

        private void serve() {
            try (Socket socket = listener.accept();
                    BufferedReader input = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                    BufferedWriter output = new BufferedWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8))) {
                reply(output, "220 localhost ESMTP ready");
                String line;
                while ((line = input.readLine()) != null) {
                    if (line.startsWith("EHLO") || line.startsWith("HELO")) {
                        reply(output, "250-localhost");
                        reply(output, "250-AUTH LOGIN");
                        reply(output, "250 8BITMIME");
                    } else if ("AUTH LOGIN".equalsIgnoreCase(line)) {
                        reply(output, "334 VXNlcm5hbWU6");
                        username = input.readLine();
                        reply(output, "334 UGFzc3dvcmQ6");
                        password = input.readLine();
                        reply(output, "235 2.7.0 Authentication successful");
                    } else if (line.startsWith("MAIL FROM:") || line.startsWith("RCPT TO:")) {
                        reply(output, "250 2.1.0 OK");
                    } else if ("DATA".equalsIgnoreCase(line)) {
                        reply(output, "354 End data with <CR><LF>.<CR><LF>");
                        StringBuilder content = new StringBuilder();
                        while ((line = input.readLine()) != null && !".".equals(line)) {
                            content.append(line).append('\n');
                        }
                        message = content.toString();
                        reply(output, "250 2.0.0 Message accepted");
                    } else if ("QUIT".equalsIgnoreCase(line)) {
                        reply(output, "221 2.0.0 Bye");
                        break;
                    } else {
                        reply(output, "250 2.0.0 OK");
                    }
                }
            } catch (Throwable ex) {
                failure = ex;
            }
        }

        private static void reply(BufferedWriter output, String line) throws IOException {
            output.write(line);
            output.write("\r\n");
            output.flush();
        }

        @Override
        public void close() throws IOException {
            listener.close();
        }
    }
}
