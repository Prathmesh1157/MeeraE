package com.meerae.dao;

import com.meerae.model.Document;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DocumentDAO {

    public int create(Document d) throws SQLException {
        String sql = "INSERT INTO documents (client_id, project_id, title, category, description, file_path, file_name, file_size, uploaded_by) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (d.getClientId() != null) ps.setInt(1, d.getClientId()); else ps.setNull(1, Types.INTEGER);
            if (d.getProjectId() != null) ps.setInt(2, d.getProjectId()); else ps.setNull(2, Types.INTEGER);
            ps.setString(3, d.getTitle());
            ps.setString(4, d.getCategory());
            ps.setString(5, d.getDescription());
            ps.setString(6, d.getFilePath());
            ps.setString(7, d.getFileName());
            ps.setLong(8, d.getFileSize());
            ps.setInt(9, d.getUploadedBy());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to create document.");
    }

    public List<Document> findForClient(int clientId, Integer projectId) throws SQLException {
        List<Document> list = new ArrayList<>();
        String sql = "SELECT d.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM documents d " +
                     "LEFT JOIN clients c ON d.client_id = c.id " +
                     "LEFT JOIN projects p ON d.project_id = p.id " +
                     "WHERE d.client_id = ? OR (d.client_id IS NULL AND (d.project_id IS NULL OR d.project_id = ?)) " +
                     "ORDER BY d.upload_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, clientId);
            if (projectId != null) ps.setInt(2, projectId); else ps.setNull(2, Types.INTEGER);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(map(rs));
            }
        }
        return list;
    }

    public List<Document> findAll() throws SQLException {
        List<Document> list = new ArrayList<>();
        String sql = "SELECT d.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM documents d " +
                     "LEFT JOIN clients c ON d.client_id = c.id " +
                     "LEFT JOIN projects p ON d.project_id = p.id " +
                     "ORDER BY d.upload_date DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Document findById(int id) throws SQLException {
        String sql = "SELECT d.*, c.full_name AS client_name, p.name AS project_name " +
                     "FROM documents d " +
                     "LEFT JOIN clients c ON d.client_id = c.id " +
                     "LEFT JOIN projects p ON d.project_id = p.id " +
                     "WHERE d.id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM documents WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Document map(ResultSet rs) throws SQLException {
        Document d = new Document();
        d.setId(rs.getInt("id"));
        int cid = rs.getInt("client_id");
        d.setClientId(rs.wasNull() ? null : cid);
        d.setClientName(rs.getString("client_name"));
        int pid = rs.getInt("project_id");
        d.setProjectId(rs.wasNull() ? null : pid);
        d.setProjectName(rs.getString("project_name"));
        d.setTitle(rs.getString("title"));
        d.setCategory(rs.getString("category"));
        d.setDescription(rs.getString("description"));
        d.setFilePath(rs.getString("file_path"));
        d.setFileName(rs.getString("file_name"));
        d.setFileSize(rs.getLong("file_size"));
        d.setUploadedBy(rs.getInt("uploaded_by"));
        d.setUploadDate(rs.getTimestamp("upload_date"));
        return d;
    }
}
