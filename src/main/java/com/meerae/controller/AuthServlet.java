package com.meerae.controller;

import com.meerae.dao.ClientDAO;
import com.meerae.model.Client;
import com.meerae.model.User;
import com.meerae.service.AuthService;
import com.meerae.service.EmailService;
import com.meerae.util.JsonUtil;
import com.meerae.util.ValidationUtil;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

@WebServlet("/api/auth/*")
@MultipartConfig
public class AuthServlet extends HttpServlet {
    private final AuthService authService = new AuthService();
    private final ClientDAO clientDAO = new ClientDAO();
    private final EmailService emailService = new EmailService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        if ("/me".equals(path)) {
            HttpSession session = req.getSession(false);
            if (session == null || session.getAttribute("userId") == null) {
                JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, "{\"loggedIn\":false}");
                return;
            }
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("loggedIn", true);
            data.put("userId", session.getAttribute("userId"));
            data.put("username", session.getAttribute("username"));
            data.put("email", session.getAttribute("email"));
            data.put("role", session.getAttribute("role"));
            data.put("fullName", session.getAttribute("fullName"));
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(data));
            return;
        }
        JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();

        switch (path) {
            case "/login" -> handleLogin(req, resp);
            case "/register" -> handleRegister(req, resp);
            case "/logout" -> handleLogout(req, resp);
            case "/forgot-password" -> handleForgotPassword(req, resp);
            case "/reset-password" -> handleResetPassword(req, resp);
            default -> JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String identifier = ValidationUtil.trimOrEmpty(req.getParameter("identifier"));
        String password = req.getParameter("password");

        if (ValidationUtil.isBlank(identifier) || ValidationUtil.isBlank(password)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Email/Username and password are required.");
            return;
        }

        try {
            User user = authService.authenticate(identifier, password);
            if (user == null) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Invalid credentials. Please try again.");
                return;
            }

            HttpSession old = req.getSession(false);
            if (old != null) old.invalidate();

            HttpSession session = req.getSession(true);
            session.setMaxInactiveInterval(30 * 60); // 30 minutes
            session.setAttribute("userId", user.getId());
            session.setAttribute("username", user.getUsername());
            session.setAttribute("email", user.getEmail());
            session.setAttribute("role", user.getRole());

            String fullName = user.getUsername();
            if ("CLIENT".equals(user.getRole())) {
                Client c = clientDAO.findByUserId(user.getId());
                if (c != null) {
                    session.setAttribute("clientId", c.getId());
                    fullName = c.getFullName();
                }
            }
            session.setAttribute("fullName", fullName);

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("role", user.getRole());
            res.put("fullName", fullName);
            res.put("redirect", "OWNER".equals(user.getRole()) ? "owner/dashboard.html" : "client/dashboard.html");
            JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(res));
        } catch (SecurityException se) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, se.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error during sign in.");
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String fullName = ValidationUtil.trimOrEmpty(req.getParameter("fullName"));
        String username = ValidationUtil.trimOrEmpty(req.getParameter("username"));
        String email = ValidationUtil.trimOrEmpty(req.getParameter("email")).toLowerCase();
        String phone = ValidationUtil.trimOrEmpty(req.getParameter("phone"));
        String address = ValidationUtil.trimOrEmpty(req.getParameter("address"));
        String password = req.getParameter("password");
        Integer projectId = ValidationUtil.parsePositiveInt(req.getParameter("projectId"));

        if (ValidationUtil.isBlank(fullName) || fullName.length() < 2) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please enter your full name.");
            return;
        }
        if (!ValidationUtil.isValidUsername(username)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Username must be 3-40 characters (letters, numbers, _, ., -).");
            return;
        }
        if (!ValidationUtil.isValidEmail(email)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please enter a valid email address.");
            return;
        }
        if (!ValidationUtil.isValidPhone(phone)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please enter a valid mobile number.");
            return;
        }
        if (!ValidationUtil.isValidPassword(password)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Password must be at least 6 characters.");
            return;
        }

        try {
            Client client = authService.registerClient(username, email, password, fullName, phone, address, projectId);
            emailService.sendWelcomeEmail(client.getEmail(), client.getFullName());
            HttpSession session = req.getSession(true);
            session.setMaxInactiveInterval(30 * 60);
            session.setAttribute("userId", client.getUserId());
            session.setAttribute("clientId", client.getId());
            session.setAttribute("username", client.getUsername());
            session.setAttribute("email", client.getEmail());
            session.setAttribute("role", "CLIENT");
            session.setAttribute("fullName", client.getFullName());

            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("message", "Registration successful. Welcome to MeeraE Developer!");
            res.put("redirect", "client/dashboard.html");
            JsonUtil.sendJson(resp, HttpServletResponse.SC_CREATED, JsonUtil.mapToJson(res));
        } catch (IllegalArgumentException iae) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_CONFLICT, iae.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to complete registration.");
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.invalidate();
        }
        JsonUtil.sendSuccess(resp, "Signed out successfully.");
    }

    private void handleForgotPassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String identifier = ValidationUtil.trimOrEmpty(req.getParameter("identifier"));
        if (ValidationUtil.isBlank(identifier)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please enter your email address or username.");
            return;
        }
        try {
            AuthService.ResetRequest reset = authService.createPasswordResetToken(identifier);
            if (reset != null) {
                User user = reset.user();
                String displayName = user.getUsername();
                if ("CLIENT".equals(user.getRole())) {
                    Client c = clientDAO.findByUserId(user.getId());
                    if (c != null && !ValidationUtil.isBlank(c.getFullName())) {
                        displayName = c.getFullName();
                    }
                }
                String resetUrl = buildResetUrl(req, reset.rawToken());
                emailService.sendPasswordResetEmail(user.getEmail(), displayName, resetUrl);
            }
            JsonUtil.sendSuccess(resp, "If an account matches that email or username, a password reset link has been sent.");
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to process password reset request.");
        }
    }

    private void handleResetPassword(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String token = ValidationUtil.trimOrEmpty(req.getParameter("token"));
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");

        if (ValidationUtil.isBlank(token)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Reset token is missing.");
            return;
        }
        if (!ValidationUtil.isValidPassword(password)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "New password must be at least 6 characters.");
            return;
        }
        if (!password.equals(confirmPassword)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Passwords do not match.");
            return;
        }

        try {
            authService.resetPasswordWithToken(token, password);
            JsonUtil.sendSuccess(resp, "Password updated successfully. You can now sign in with your new password.");
        } catch (IllegalArgumentException iae) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, iae.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to update password.");
        }
    }

    private String buildResetUrl(HttpServletRequest req, String rawToken) {
        String portalUrl = System.getenv("MEERAE_PORTAL_URL");
        String baseUrl;
        if (!ValidationUtil.isBlank(portalUrl)) {
            String trimmed = portalUrl.trim();
            if (trimmed.endsWith("/login.html")) {
                baseUrl = trimmed.substring(0, trimmed.length() - "/login.html".length());
            } else if (trimmed.endsWith("/")) {
                baseUrl = trimmed.substring(0, trimmed.length() - 1);
            } else {
                baseUrl = trimmed;
            }
        } else {
            int port = req.getServerPort();
            boolean defaultPort = ("http".equalsIgnoreCase(req.getScheme()) && port == 80)
                    || ("https".equalsIgnoreCase(req.getScheme()) && port == 443);
            baseUrl = req.getScheme() + "://" + req.getServerName()
                    + (defaultPort ? "" : ":" + port)
                    + req.getContextPath();
        }
        return baseUrl + "/reset-password.html?token=" + rawToken;
    }
}
