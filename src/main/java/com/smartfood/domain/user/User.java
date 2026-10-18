package com.smartfood.domain.user;

public class User {
	private final String id;
    private final String username;
    private final String password;
    private final Role role;

    public User(String id, String username, String password, Role role) {
        this.id = id;
        this.username = username;
        this.password = password;
        this.role = role;
    }

    public boolean credentialsMatch(String usernameAttempt, String passwordAttempt) {
        return username.equals(usernameAttempt) && password.equals(passwordAttempt);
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
