package com.meerae.dao;

import com.meerae.util.DBConnection;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Manages password reset tokens in the password_resets table.
 */
public class PasswordResetDAO {

    private static final String CREATE_TABLE_SQL =
            "CREATE TABLE IF NOT EXISTS password_resets ("
            + "id INT AUTO_INCREMENT PRIMARY KEY, "
            + "user_id INT NOT NULL, "
            + "token_hash VARCHAR(64) NOT NULL UNIQUE, "
            + "expires_at TIMESTAMP NOT NULL, "
            + "used BOOLEAN DEFAULT FALSE, "
            + "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, "
            + "INDEX idx_token_hash (token_hash), "
            + "CONSTRAINT fk_password_resets_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE"
            + ") ENGINE=InnoDB";

    public void createToken(int userId, String tokenHash, int ttlMinutes) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            ensureTable(conn);
            try (PreparedStatement invalidate = conn.prepareStatement(
                    "UPDATE password_resets SET used = TRUE WHERE user_id = ? AND used = FALSE")) {
                invalidate.setInt(1, userId);
                invalidate.executeUpdate();
            }
            String insertSql = "INSERT INTO password_resets (user_id, token_hash, expires_at, used) "
                    + "VALUES (?, ?, DATE_ADD(NOW(), INTERVAL ? MINUTE), FALSE)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setInt(1, userId);
                ps.setString(2, tokenHash);
                ps.setInt(3, ttlMinutes);
                ps.executeUpdate();
            }
        }
    }

    public Integer findValidUserIdByTokenHash(String tokenHash) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            ensureTable(conn);
            String sql = "SELECT user_id FROM password_resets "
                    + "WHERE token_hash = ? AND used = FALSE AND expires_at > NOW() LIMIT 1";
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setString(1, tokenHash);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt("user_id");
                    }
                }
            }
        }
        return null;
    }

    public void markUsedForUser(int userId) throws SQLException {
        try (Connection conn = DBConnection.getConnection()) {
            ensureTable(conn);
            try (PreparedStatement ps = conn.prepareStatement(
                    "UPDATE password_resets SET used = TRUE WHERE user_id = ? AND used = FALSE")) {
                ps.setInt(1, userId);
                ps.executeUpdate();
            }
        }
    }

    private void ensureTable(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute(CREATE_TABLE_SQL);
        }
    }
}
