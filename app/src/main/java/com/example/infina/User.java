package com.example.infina;

/**
 * Data model representing a registered user in the app.
 * Stores all user credentials and profile information used for local SQLite storage
 * and CleverTap profile updates.
 */
public class User {
    String username;
    String phone;
    String email;
    String password;
    String name;

    /**
     * Constructs a new User with all required fields.
     *
     * @param username unique identifier used for login and CleverTap Identity
     * @param phone    user's phone number
     * @param email    user's email address
     * @param password user's login password (stored as plain text in local DB)
     * @param name     user's display name shown in the app
     */
    public User(String username, String phone, String email, String password, String name) {
        this.username = username;
        this.phone = phone;
        this.email = email;
        this.password = password;
        this.name = name;
    }
}
