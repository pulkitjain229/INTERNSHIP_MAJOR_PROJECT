package com.example.banking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

public class UserService {
    public User register(String fullName, String email, String password) throws SQLException {
        validateRegistration(fullName, email, password);

        String salt = PasswordUtil.createSalt();
        String hash = PasswordUtil.hashPassword(password, salt);
        String sql = "INSERT INTO users(full_name, email, password_hash, password_salt) VALUES (?, ?, ?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, fullName);
            statement.setString(2, email);
            statement.setString(3, hash);
            statement.setString(4, salt);
            statement.executeUpdate();

            ResultSet keys = statement.getGeneratedKeys();
            if (keys.next()) {
                return new User(keys.getInt(1), fullName, email);
            }
        }

        throw new SQLException("User registration failed.");
    }

    public User login(String email, String password) throws SQLException {
        if (email == null || email.trim().isEmpty()) {
            throw new IllegalArgumentException("Email is required.");
        }
        if (password == null || password.isEmpty()) {
            throw new IllegalArgumentException("Password is required.");
        }

        String sql = "SELECT user_id, full_name, email, password_hash, password_salt FROM users WHERE email = ?";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, email);
            ResultSet result = statement.executeQuery();

            if (result.next()) {
                String storedHash = result.getString("password_hash");
                String salt = result.getString("password_salt");

                if (PasswordUtil.checkPassword(password, salt, storedHash)) {
                    return new User(
                            result.getInt("user_id"),
                            result.getString("full_name"),
                            result.getString("email")
                    );
                }
            }
        }

        throw new IllegalArgumentException("Invalid email or password.");
    }

    private void validateRegistration(String fullName, String email, String password) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Full name is required.");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("Valid email is required.");
        }
        if (password == null || password.length() < 6) {
            throw new IllegalArgumentException("Password must have at least 6 characters.");
        }
    }
}
