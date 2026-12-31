package com.meerae.dao;

import com.meerae.model.Agreement;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AgreementDAO {

    public int create(Agreement a) throws SQLException {
        String sql = "INSERT INTO agreements (client_id, project_id, title, description, file_path, file_name, file_size, status, uploaded_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setInt(1, a.getClientId());
            if (a.getProjectId() != null) ps.setInt(2, a.getProjectId()); else ps.setNull(2, Types.INTEGER);
            ps.setString(3, a.getTitle());
            ps.setString(4, a.getDescription());
            ps.setString(5, a.getFilePath());
            ps.setString(6, a.getFileName());
            ps.setLong(7, a.getFileSize());
            ps.setString(8, a.getStatus() == null ? "Active" : a.getStatus());
            ps.setInt(9, a.getUploadedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to create agreement.");
    }

    public List<Agreement> findByClientId(int clientId) throws SQLException {
        List<Agreement> list = new ArrayList<>();
        String sql = "SELECT a.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM agreements a " +
                     "JOIN clients c ON a.client_id = c.id " +
                     "LEFT JOIN projects p ON a.project_id = p.id " +
                     "WHERE a.client_id = ? ORDER BY a.upload_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public List<Agreement> findAll() throws SQLException {
        List<Agreement> list = new ArrayList<>();
        String sql = "SELECT a.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM agreements a " +
                     "JOIN clients c ON a.client_id = c.id " +
                     "LEFT JOIN projects p ON a.project_id = p.id " +
                     "ORDER BY a.upload_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Agreement findById(int id) throws SQLException {
        String sql = "SELECT a.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM agreements a " +
                     "JOIN clients c ON a.client_id = c.id " +
                     "LEFT JOIN projects p ON a.project_id = p.id " +
                     "WHERE a.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public void update(Agreement a) throws SQLException {
        String sql = "UPDATE agreements SET title = ?, description = ?, status = ?, file_path = ?, file_name = ?, file_size = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, a.getTitle());
            ps.setString(2, a.getDescription());
            ps.setString(3, a.getStatus());
            ps.setString(4, a.getFilePath());
            ps.setString(5, a.getFileName());
            ps.setLong(6, a.getFileSize());
            ps.setInt(7, a.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM agreements WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM agreements";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Agreement map(ResultSet rs) throws SQLException {
        Agreement a = new Agreement();
        a.setId(rs.getInt("id"));
        a.setClientId(rs.getInt("client_id"));
        a.setClientName(rs.getString("client_name"));
        int pid = rs.getInt("project_id");
        a.setProjectId(rs.wasNull() ? null : pid);
        a.setProjectName(rs.getString("project_name"));
        a.setTitle(rs.getString("title"));
        a.setDescription(rs.getString("description"));
        a.setFilePath(rs.getString("file_path"));
        a.setFileName(rs.getString("file_name"));
        a.setFileSize(rs.getLong("file_size"));
        a.setStatus(rs.getString("status"));
        a.setUploadedBy(rs.getInt("uploaded_by"));
        a.setUploadDate(rs.getTimestamp("upload_date"));
        return a;
    }
}
