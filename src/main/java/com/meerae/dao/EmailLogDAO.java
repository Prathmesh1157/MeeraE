package com.meerae.dao;

import com.meerae.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * Persists audit records of automatic email notifications in the email_logs table.
 */
public class EmailLogDAO {

    public void log(String recipientEmail, String subject, String eventType, String status, String errorMessage) {
        String sql = "INSERT INTO email_logs (recipient_email, subject, event_type, status, error_message) VALUES (?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, truncate(recipientEmail, 120));
            ps.setString(2, truncate(subject, 255));
            ps.setString(3, truncate(eventType, 80));
            ps.setString(4, status);
            ps.setString(5, errorMessage);
            ps.executeUpdate();
        } catch (SQLException e) {
            System.err.println("[EmailLogDAO] Could not write to email_logs: " + e.getMessage());
        }
    }

    private String truncate(String value, int maxLen) {
        if (value == null) return "";
        return value.length() <= maxLen ? value : value.substring(0, maxLen);
    }
}
