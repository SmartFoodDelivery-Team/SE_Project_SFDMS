package com.smartfood.domain.user;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class User {
    private static final int PASSWORD_ITERATIONS = 600_000;
<<<<<<< Updated upstream
=======
    private static final SecureRandom PASSWORD_RANDOM = new SecureRandom();
>>>>>>> Stashed changes

    private final String id;
    private final String username;
    private final String password;
    private final Role role;

    public User(String id, String username, String password, Role role) {
        this.id = id;
        this.username = username;
        this.password = isPasswordHash(password) ? password : hashPassword(password);
        this.role = role;
    }

    public boolean credentialsMatch(String usernameAttempt, String passwordAttempt) {
        if (username == null || !username.equals(usernameAttempt) || passwordAttempt == null
                || !isPasswordHash(password)) {
            return false;
        }
        PBEKeySpec spec = null;
        try {
            String[] parts = password.split("\\$", 4);
            byte[] salt = Base64.getDecoder().decode(parts[2]);
            byte[] expected = Base64.getDecoder().decode(parts[3]);
            int iterations = Integer.parseInt(parts[1]);
            if (iterations < 1 || expected.length == 0) {
                return false;
            }
            spec = new PBEKeySpec(passwordAttempt.toCharArray(), salt, iterations, expected.length * 8);
            byte[] actual = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return MessageDigest.isEqual(expected, actual);
        } catch (Exception e) {
            return false;
        } finally {
            if (spec != null) {
                spec.clearPassword();
            }
        }
    }

    /** Returns the one-way password hash for persistence; the original password is never retained. */
    public String credentialForStorage() {
        return password;
    }

	public static String hashPassword(String value) {
        if (value == null) {
            throw new IllegalArgumentException("Password is required");
        }
        byte[] salt = new byte[16];
<<<<<<< Updated upstream
        new SecureRandom().nextBytes(salt);
=======
        PASSWORD_RANDOM.nextBytes(salt);
>>>>>>> Stashed changes
        PBEKeySpec spec = new PBEKeySpec(value.toCharArray(), salt, PASSWORD_ITERATIONS, 256);
        try {
            byte[] hash = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return "pbkdf2$" + PASSWORD_ITERATIONS + "$" + Base64.getEncoder().encodeToString(salt) + "$"
                    + Base64.getEncoder().encodeToString(hash);
        } catch (Exception e) {
            throw new IllegalStateException("Password hashing is unavailable", e);
        } finally {
            spec.clearPassword();
        }
    }

    private static boolean isPasswordHash(String value) {
        if (value == null || !value.startsWith("pbkdf2$")) {
            return false;
        }
        String[] parts = value.split("\\$", 4);
        return parts.length == 4;
    }

    public String getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public Role getRole() {
        return role;
    }

}
