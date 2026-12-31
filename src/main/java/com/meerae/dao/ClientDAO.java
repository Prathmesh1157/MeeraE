package com.meerae.dao;

import com.meerae.model.Client;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClientDAO {

    public int createClient(Connection conn, int userId, String fullName, String phone, String address, Integer projectId, String unitNumber) throws SQLException {
        String sql = "INSERT INTO clients (user_id, full_name, phone, address, project_id, unit_number, is_blocked) VALUES (?, ?, ?, ?, ?, ?, FALSE)";
        try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, userId);
            ps.setString(2, fullName);
            ps.setString(3, phone);
            ps.setString(4, address == null ? "" : address);
            if (projectId != null) ps.setInt(5, projectId); else ps.setNull(5, Types.INTEGER);
            ps.setString(6, (unitNumber == null || unitNumber.isBlank()) ? "TBD" : unitNumber);
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to create client profile.");
    }

    public Client findByUserId(int userId) throws SQLException {
        String sql = "SELECT c.*, u.username, u.email, p.name AS project_name " +
                     "FROM clients c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE c.user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public Client findById(int clientId) throws SQLException {
        String sql = "SELECT c.*, u.username, u.email, p.name AS project_name " +
                     "FROM clients c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE c.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public List<Client> findAll(String search) throws SQLException {
        List<Client> list = new ArrayList<>();
        boolean hasSearch = search != null && !search.isBlank();
        String sql = "SELECT c.*, u.username, u.email, p.name AS project_name " +
                     "FROM clients c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     (hasSearch ? "WHERE LOWER(c.full_name) LIKE ? OR LOWER(u.email) LIKE ? OR LOWER(c.phone) LIKE ? OR LOWER(IFNULL(p.name,'')) LIKE ? " : "") +
                     "ORDER BY c.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (hasSearch) {
                String q = "%" + search.trim().toLowerCase() + "%";
                ps.setString(1, q);
                ps.setString(2, q);
                ps.setString(3, q);
                ps.setString(4, q);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public void updateProfile(int userId, String fullName, String phone, String address) throws SQLException {
        String sql = "UPDATE clients SET full_name = ?, phone = ?, address = ? WHERE user_id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, fullName);
            ps.setString(2, phone);
            ps.setString(3, address);
            ps.setInt(4, userId);
            ps.executeUpdate();
        }
    }

    public void updateProjectAssignment(int clientId, Integer projectId, String unitNumber) throws SQLException {
        String sql = "UPDATE clients SET project_id = ?, unit_number = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (projectId != null) ps.setInt(1, projectId); else ps.setNull(1, Types.INTEGER);
            ps.setString(2, (unitNumber == null || unitNumber.isBlank()) ? "TBD" : unitNumber);
            ps.setInt(3, clientId);
            ps.executeUpdate();
        }
    }

    public void setBlocked(int clientId, boolean blocked) throws SQLException {
        String sql = "UPDATE clients SET is_blocked = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setBoolean(1, blocked);
            ps.setInt(2, clientId);
            ps.executeUpdate();
        }
    }

    public List<Client> findByProjectId(int projectId) throws SQLException {
        List<Client> list = new ArrayList<>();
        String sql = "SELECT c.*, u.username, u.email, p.name AS project_name " +
                     "FROM clients c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE c.project_id = ? AND c.is_blocked = FALSE AND u.is_active = TRUE";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, projectId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public List<Client> findAllActiveUnblocked() throws SQLException {
        List<Client> list = new ArrayList<>();
        String sql = "SELECT c.*, u.username, u.email, p.name AS project_name " +
                     "FROM clients c " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE c.is_blocked = FALSE AND u.is_active = TRUE " +
                     "ORDER BY c.created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM clients";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Client map(ResultSet rs) throws SQLException {
        Client c = new Client();
        c.setId(rs.getInt("id"));
        c.setUserId(rs.getInt("user_id"));
        c.setUsername(rs.getString("username"));
        c.setEmail(rs.getString("email"));
        c.setFullName(rs.getString("full_name"));
        c.setPhone(rs.getString("phone"));
        c.setAddress(rs.getString("address"));
        int pid = rs.getInt("project_id");
        c.setProjectId(rs.wasNull() ? null : pid);
        c.setProjectName(rs.getString("project_name"));
        c.setUnitNumber(rs.getString("unit_number"));
        c.setBlocked(rs.getBoolean("is_blocked"));
        c.setCreatedAt(rs.getTimestamp("created_at"));
        return c;
    }
}
