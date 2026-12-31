package com.meerae.dao;

import com.meerae.model.Owner;
import com.meerae.util.DBConnection;
import java.sql.*;

public class OwnerDAO {

    public void createOwner(Connection conn, int userId, String fullName, String phone, String designation, String bio) throws SQLException {
        String sql = "INSERT INTO owners (user_id, full_name, phone, designation, bio) VALUES (?, ?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, fullName);
            ps.setString(3, phone);
            ps.setString(4, designation);
            ps.setString(5, bio);
            ps.executeUpdate();
        }
    }

    public Owner findByUserId(int userId) throws SQLException {
        String sql = "SELECT o.*, u.username, u.email FROM owners o JOIN users u ON o.user_id = u.id WHERE o.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    Owner o = new Owner();
                    o.setId(rs.getInt("id"));
                    o.setUserId(rs.getInt("user_id"));
                    o.setUsername(rs.getString("username"));
                    o.setEmail(rs.getString("email"));
                    o.setFullName(rs.getString("full_name"));
                    o.setPhone(rs.getString("phone"));
                    o.setDesignation(rs.getString("designation"));
                    o.setBio(rs.getString("bio"));
                    o.setCreatedAt(rs.getTimestamp("created_at"));
                    return o;
                }
            }
        }
        return null;
    }

    public void updateProfile(int userId, String fullName, String phone, String designation, String bio) throws SQLException {
        String sql = "UPDATE owners SET full_name = ?, phone = ?, designation = ?, bio = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setString(3, designation);
            ps.setString(4, bio);
            ps.setInt(5, userId);
            ps.executeUpdate();
        }
    }
}
