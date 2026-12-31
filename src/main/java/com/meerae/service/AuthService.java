package com.meerae.service;

import com.meerae.dao.ClientDAO;
import com.meerae.dao.OwnerDAO;
import com.meerae.dao.PasswordResetDAO;
import com.meerae.dao.UserDAO;
import com.meerae.model.Client;
import com.meerae.model.User;
import com.meerae.util.DBConnection;
import com.meerae.util.PasswordUtil;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Base64;
import java.util.HexFormat;

/**
 * Handles registration, authentication, password resets, and initial demo account seeding.
 */
public class AuthService {
    private static final int RESET_TOKEN_TTL_MINUTES = 30;
    private static final SecureRandom RANDOM = new SecureRandom();

    private final UserDAO userDAO = new UserDAO();
    private final ClientDAO clientDAO = new ClientDAO();
    private final OwnerDAO ownerDAO = new OwnerDAO();
    private final PasswordResetDAO passwordResetDAO = new PasswordResetDAO();

    public record ResetRequest(User user, String rawToken) {}

    public Client registerClient(String username, String email, String password, String fullName, String phone, String address, Integer projectId) throws SQLException {
        if (userDAO.existsByEmailOrUsername(email, username)) {
            throw new IllegalArgumentException("An account with that email or username already exists.");
        }
        String hash = PasswordUtil.hashPassword(password);
        try (Connection conn = DBConnection.getConnection()) {
            conn.setAutoCommit(false);
            try {
                int userId = userDAO.createUser(conn, username, email, hash, "CLIENT");
                clientDAO.createClient(conn, userId, fullName, phone, address, projectId, "TBD");
                conn.commit();
                return clientDAO.findByUserId(userId);
            } catch (SQLException ex) {
                conn.rollback();
                throw ex;
            } finally {
                conn.setAutoCommit(true);
            }
        }
    }

    public User authenticate(String identifier, String password) throws SQLException {
        User user = userDAO.findByEmailOrUsername(identifier);
        if (user == null || !PasswordUtil.verifyPassword(password, user.getPasswordHash())) {
            return null;
        }
        if (!user.isActive()) {
            throw new SecurityException("This account has been deactivated.");
        }
        if ("CLIENT".equals(user.getRole())) {
            Client c = clientDAO.findByUserId(user.getId());
            if (c != null && c.isBlocked()) {
                throw new SecurityException("Your client account has been suspended. Please contact MeeraE Developer support.");
            }
        }
        return user;
    }

    public ResetRequest createPasswordResetToken(String identifier) throws SQLException {
        User user = userDAO.findByEmailOrUsername(identifier);
        if (user == null || !user.isActive()) {
            return null;
        }
        if ("CLIENT".equals(user.getRole())) {
            Client c = clientDAO.findByUserId(user.getId());
            if (c != null && c.isBlocked()) {
                return null;
            }
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String rawToken = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        passwordResetDAO.createToken(user.getId(), sha256Hex(rawToken), RESET_TOKEN_TTL_MINUTES);
        return new ResetRequest(user, rawToken);
    }

    public void resetPasswordWithToken(String rawToken, String newPassword) throws SQLException {
        if (rawToken == null || rawToken.isBlank()) {
            throw new IllegalArgumentException("Reset link is invalid or missing.");
        }
        Integer userId = passwordResetDAO.findValidUserIdByTokenHash(sha256Hex(rawToken.trim()));
        if (userId == null) {
            throw new IllegalArgumentException("This reset link is invalid or has expired. Please request a new one.");
        }
        userDAO.updatePassword(userId, PasswordUtil.hashPassword(newPassword));
        passwordResetDAO.markUsedForUser(userId);
    }

    private static String sha256Hex(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 unavailable", e);
        }
    }

    public void seedDefaultAccountsIfEmpty() {
        try {
            if (userDAO.countAll() > 0) return;

            try (Connection conn = DBConnection.getConnection()) {
                conn.setAutoCommit(false);
                try {
                    // Default Owner account
                    int ownerUserId = userDAO.createUser(
                        conn,
                        "meerae_owner",
                        "owner@meeraedeveloper.com",
                        PasswordUtil.hashPassword("Owner@123"),
                        "OWNER"
                    );
                    ownerDAO.createOwner(
                        conn,
                        ownerUserId,
                        "Vikramaditya Mehta",
                        "+91 98200 11223",
                        "Managing Director",
                        "Leading MeeraE Developer's architectural vision and luxury residential portfolio."
                    );

                    // Default Sample Client account
                    int clientUserId = userDAO.createUser(
                        conn,
                        "arjun_kapoor",
                        "client@meeraedeveloper.com",
                        PasswordUtil.hashPassword("Client@123"),
                        "CLIENT"
                    );
                    clientDAO.createClient(
                        conn,
                        clientUserId,
                        "Arjun Kapoor",
                        "+91 98111 44556",
                        "14B, Marine Drive, Mumbai 400020",
                        1,
                        "Tower A - 4201"
                    );

                    conn.commit();
                    System.out.println("[MeeraE] Seeded default Owner and Client accounts.");
                } catch (SQLException ex) {
                    conn.rollback();
                    System.err.println("[MeeraE] Failed to seed default accounts: " + ex.getMessage());
                } finally {
                    conn.setAutoCommit(true);
                }
            }
        } catch (Exception e) {
            System.err.println("[MeeraE] Startup seed skipped (verify MySQL is running and meerae_db exists): " + e.getMessage());
        }
    }
}
