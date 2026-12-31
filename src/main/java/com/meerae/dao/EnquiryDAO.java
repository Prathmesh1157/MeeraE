package com.meerae.dao;

import com.meerae.model.Enquiry;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class EnquiryDAO {

    public int create(Enquiry e) throws SQLException {
        String sql = "INSERT INTO enquiries (full_name, email, mobile, interested_project, property_type, budget_range, message, status) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, 'New')";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, e.getFullName());
            ps.setString(2, e.getEmail());
            ps.setString(3, e.getMobile());
            ps.setString(4, e.getInterestedProject());
            ps.setString(5, e.getPropertyType());
            ps.setString(6, e.getBudgetRange());
            ps.setString(7, e.getMessage());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to save enquiry.");
    }

    public List<Enquiry> findAll(String search, String status) throws SQLException {
        List<Enquiry> list = new ArrayList<>();
        StringBuilder sb = new StringBuilder("SELECT * FROM enquiries WHERE 1=1");
        List<String> params = new ArrayList<>();
        if (search != null && !search.isBlank()) {
            sb.append(" AND (LOWER(full_name) LIKE ? OR LOWER(email) LIKE ? OR LOWER(mobile) LIKE ? OR LOWER(interested_project) LIKE ?)");
            String q = "%" + search.trim().toLowerCase() + "%";
            params.add(q); params.add(q); params.add(q); params.add(q);
        }
        if (status != null && !status.isBlank() && !status.equalsIgnoreCase("ALL")) {
            sb.append(" AND status = ?");
            params.add(status.trim());
        }
        sb.append(" ORDER BY created_at DESC");

        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sb.toString())) {
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public void updateStatus(int id, String status) throws SQLException {
        String sql = "UPDATE enquiries SET status = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setInt(2, id);
            ps.executeUpdate();
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = status == null
            ? "SELECT COUNT(*) FROM enquiries"
            : "SELECT COUNT(*) FROM enquiries WHERE status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (status != null) ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private Enquiry map(ResultSet rs) throws SQLException {
        Enquiry e = new Enquiry();
        e.setId(rs.getInt("id"));
        e.setFullName(rs.getString("full_name"));
        e.setEmail(rs.getString("email"));
        e.setMobile(rs.getString("mobile"));
        e.setInterestedProject(rs.getString("interested_project"));
        e.setPropertyType(rs.getString("property_type"));
        e.setBudgetRange(rs.getString("budget_range"));
        e.setMessage(rs.getString("message"));
        e.setStatus(rs.getString("status"));
        e.setCreatedAt(rs.getTimestamp("created_at"));
        return e;
    }
}
