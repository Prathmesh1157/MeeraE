package com.meerae.dao;

import com.meerae.model.Complaint;
import com.meerae.model.ComplaintImage;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ComplaintDAO {

    public int create(Complaint c, List<ComplaintImage> images) throws SQLException {
        String sql = "INSERT INTO complaints (client_id, title, description, status) VALUES (?, ?, ?, 'Pending')";
        String imgSql = "INSERT INTO complaint_images (complaint_id, image_path, file_name) VALUES (?, ?, ?)";
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int complaintId;
                try (PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                    ps.setInt(1, c.getClientId());
                    ps.setString(2, c.getTitle());
                    ps.setString(3, c.getDescription());
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        if (!keys.next()) throw new SQLException("Failed to insert complaint.");
                        complaintId = keys.getInt(1);
                    }
                }
                if (images != null && !images.isEmpty()) {
                    try (PreparedStatement ips = conn.prepareStatement(imgSql)) {
                        for (ComplaintImage img : images) {
                            ips.setInt(1, complaintId);
                            ips.setString(2, img.getImagePath());
                            ips.setString(3, img.getFileName());
                            ips.addBatch();
                        }
                        ips.executeBatch();
                    }
                }
                conn.commit();
                return complaintId;
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public List<Complaint> findByClientId(int clientId) throws SQLException {
        String sql = "SELECT cmp.*, c.full_name AS client_name, u.email AS client_email, p.name AS project_name " +
                     "FROM complaints cmp " +
                     "JOIN clients c ON cmp.client_id = c.id " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE cmp.client_id = ? ORDER BY cmp.created_at DESC";
        return queryWithImages(sql, clientId);
    }

    public Complaint findById(int complaintId) throws SQLException {
        String sql = "SELECT cmp.*, c.full_name AS client_name, u.email AS client_email, p.name AS project_name " +
                     "FROM complaints cmp " +
                     "JOIN clients c ON cmp.client_id = c.id " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "WHERE cmp.id = ?";
        List<Complaint> res = queryWithImages(sql, complaintId);
        return res.isEmpty() ? null : res.get(0);
    }

    public List<Complaint> findAll() throws SQLException {
        String sql = "SELECT cmp.*, c.full_name AS client_name, u.email AS client_email, p.name AS project_name " +
                     "FROM complaints cmp " +
                     "JOIN clients c ON cmp.client_id = c.id " +
                     "JOIN users u ON c.user_id = u.id " +
                     "LEFT JOIN projects p ON c.project_id = p.id " +
                     "ORDER BY cmp.created_at DESC";
        return queryWithImages(sql, null);
    }

    public void updateStatusAndResponse(int complaintId, String status, String ownerResponse) throws SQLException {
        String sql = "UPDATE complaints SET status = ?, owner_response = ? WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, status);
            ps.setString(2, ownerResponse);
            ps.setInt(3, complaintId);
            ps.executeUpdate();
        }
    }

    public int countByStatus(String status) throws SQLException {
        String sql = status == null
            ? "SELECT COUNT(*) FROM complaints"
            : "SELECT COUNT(*) FROM complaints WHERE status = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (status != null) ps.setString(1, status);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private List<Complaint> queryWithImages(String sql, Integer clientIdFilter) throws SQLException {
        List<Complaint> list = new ArrayList<>();
        Map<Integer, Complaint> byId = new HashMap<>();
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            if (clientIdFilter != null) ps.setInt(1, clientIdFilter);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Complaint cmp = new Complaint();
                    cmp.setId(rs.getInt("id"));
                    cmp.setClientId(rs.getInt("client_id"));
                    cmp.setClientName(rs.getString("client_name"));
                    cmp.setClientEmail(rs.getString("client_email"));
                    cmp.setProjectName(rs.getString("project_name"));
                    cmp.setTitle(rs.getString("title"));
                    cmp.setDescription(rs.getString("description"));
                    cmp.setStatus(rs.getString("status"));
                    cmp.setOwnerResponse(rs.getString("owner_response"));
                    cmp.setCreatedAt(rs.getTimestamp("created_at"));
                    cmp.setUpdatedAt(rs.getTimestamp("updated_at"));
                    list.add(cmp);
                    byId.put(cmp.getId(), cmp);
                }
            }

            if (!list.isEmpty()) {
                String imgSql = "SELECT * FROM complaint_images ORDER BY id ASC";
                try (PreparedStatement ips = conn.prepareStatement(imgSql);
                     ResultSet irs = ips.executeQuery()) {
                    while (irs.next()) {
                        int cid = irs.getInt("complaint_id");
                        Complaint parent = byId.get(cid);
                        if (parent != null) {
                            ComplaintImage img = new ComplaintImage();
                            img.setId(irs.getInt("id"));
                            img.setComplaintId(cid);
                            img.setImagePath(irs.getString("image_path"));
                            img.setFileName(irs.getString("file_name"));
                            img.setUploadedAt(irs.getTimestamp("uploaded_at"));
                            parent.getImages().add(img);
                        }
                    }
                }
            }
        }
        return list;
    }
}
