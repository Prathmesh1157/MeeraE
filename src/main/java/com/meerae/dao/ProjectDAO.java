package com.meerae.dao;

import com.meerae.model.Project;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ProjectDAO {

    public List<Project> findAll() throws SQLException {
        List<Project> list = new ArrayList<>();
        String sql = "SELECT * FROM projects ORDER BY created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Project findById(int id) throws SQLException {
        String sql = "SELECT * FROM projects WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public int create(Project p) throws SQLException {
        String sql = "INSERT INTO projects (name, location, property_type, status, price_range, area_sqft, short_description, full_description, image_path, amenities) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getLocation());
            ps.setString(3, p.getPropertyType());
            ps.setString(4, p.getStatus());
            ps.setString(5, p.getPriceRange());
            ps.setString(6, p.getAreaSqft());
            ps.setString(7, p.getShortDescription());
            ps.setString(8, p.getFullDescription());
            ps.setString(9, p.getImagePath());
            ps.setString(10, p.getAmenities());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to create project.");
    }

    public void update(Project p) throws SQLException {
        String sql = "UPDATE projects SET name=?, location=?, property_type=?, status=?, price_range=?, area_sqft=?, " +
                     "short_description=?, full_description=?, image_path=?, amenities=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, p.getName());
            ps.setString(2, p.getLocation());
            ps.setString(3, p.getPropertyType());
            ps.setString(4, p.getStatus());
            ps.setString(5, p.getPriceRange());
            ps.setString(6, p.getAreaSqft());
            ps.setString(7, p.getShortDescription());
            ps.setString(8, p.getFullDescription());
            ps.setString(9, p.getImagePath());
            ps.setString(10, p.getAmenities());
            ps.setInt(11, p.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM projects WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    public int countAll() throws SQLException {
        String sql = "SELECT COUNT(*) FROM projects";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            return rs.next() ? rs.getInt(1) : 0;
        }
    }

    private Project map(ResultSet rs) throws SQLException {
        Project p = new Project();
        p.setId(rs.getInt("id"));
        p.setName(rs.getString("name"));
        p.setLocation(rs.getString("location"));
        p.setPropertyType(rs.getString("property_type"));
        p.setStatus(rs.getString("status"));
        p.setPriceRange(rs.getString("price_range"));
        p.setAreaSqft(rs.getString("area_sqft"));
        p.setShortDescription(rs.getString("short_description"));
        p.setFullDescription(rs.getString("full_description"));
        p.setImagePath(rs.getString("image_path"));
        p.setAmenities(rs.getString("amenities"));
        p.setCreatedAt(rs.getTimestamp("created_at"));
        return p;
    }
}
