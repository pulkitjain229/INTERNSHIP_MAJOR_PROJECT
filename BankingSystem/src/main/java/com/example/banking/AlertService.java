package com.example.banking;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class AlertService {
    public void addAlert(int userId, String message) throws SQLException {
        String sql = "INSERT INTO alerts(user_id, message) VALUES (?, ?)";

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            statement.setString(2, message);
            statement.executeUpdate();
        }
    }

    public String getAlerts(int userId) throws SQLException {
        String sql = "SELECT message, created_at FROM alerts WHERE user_id = ? ORDER BY created_at DESC";
        StringBuilder text = new StringBuilder();

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, userId);
            ResultSet result = statement.executeQuery();

            while (result.next()) {
                text.append(result.getTimestamp("created_at"));
                text.append(" - ");
                text.append(result.getString("message"));
                text.append("\n");
            }
        }

        if (text.length() == 0) {
            return "No alerts found.";
        }
        return text.toString();
    }
}
