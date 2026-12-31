package com.meerae.dao;

import com.meerae.model.Blog;
import com.meerae.util.DBConnection;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class BlogDAO {

    public List<Blog> findAll() throws SQLException {
        List<Blog> list = new ArrayList<>();
        String sql = "SELECT * FROM blogs ORDER BY published_date DESC, created_at DESC";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {
            while (rs.next()) list.add(map(rs));
        }
        return list;
    }

    public Blog findById(int id) throws SQLException {
        String sql = "SELECT * FROM blogs WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) return map(rs);
            }
        }
        return null;
    }

    public int create(Blog b) throws SQLException {
        String sql = "INSERT INTO blogs (title, slug, category, short_description, content, image_path, author_name, published_date) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, b.getTitle());
            ps.setString(2, b.getSlug());
            ps.setString(3, b.getCategory());
            ps.setString(4, b.getShortDescription());
            ps.setString(5, b.getContent());
            ps.setString(6, b.getImagePath());
            ps.setString(7, b.getAuthorName());
            ps.setDate(8, b.getPublishedDate());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getInt(1);
            }
        }
        throw new SQLException("Failed to create blog post.");
    }

    public void update(Blog b) throws SQLException {
        String sql = "UPDATE blogs SET title=?, category=?, short_description=?, content=?, image_path=?, author_name=?, published_date=? WHERE id=?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, b.getTitle());
            ps.setString(2, b.getCategory());
            ps.setString(3, b.getShortDescription());
            ps.setString(4, b.getContent());
            ps.setString(5, b.getImagePath());
            ps.setString(6, b.getAuthorName());
            ps.setDate(7, b.getPublishedDate());
            ps.setInt(8, b.getId());
            ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        String sql = "DELETE FROM blogs WHERE id = ?";
        try (Connection conn = DBConnection.getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, id);
            ps.executeUpdate();
        }
    }

    private Blog map(ResultSet rs) throws SQLException {
        Blog b = new Blog();
        b.setId(rs.getInt("id"));
        b.setTitle(rs.getString("title"));
        b.setSlug(rs.getString("slug"));
        b.setCategory(rs.getString("category"));
        b.setShortDescription(rs.getString("short_description"));
        b.setContent(rs.getString("content"));
        b.setImagePath(rs.getString("image_path"));
        b.setAuthorName(rs.getString("author_name"));
        b.setPublishedDate(rs.getDate("published_date"));
        b.setCreatedAt(rs.getTimestamp("created_at"));
        return b;
    }
}
