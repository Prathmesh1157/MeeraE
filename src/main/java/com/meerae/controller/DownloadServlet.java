package com.meerae.controller;

import com.meerae.dao.AgreementDAO;
import com.meerae.dao.ClientDAO;
import com.meerae.dao.DocumentDAO;
import com.meerae.model.Agreement;
import com.meerae.model.Client;
import com.meerae.model.Document;
import com.meerae.util.FileUploadUtil;
import com.meerae.util.JsonUtil;
import com.meerae.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;

/**
 * Authorized file download endpoint for Agreements and Property Documents.
 * Prevents unauthorized cross-client or unauthenticated downloads.
 */
@WebServlet("/api/download")
public class DownloadServlet extends HttpServlet {
    private final AgreementDAO agreementDAO = new AgreementDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();
    private final ClientDAO clientDAO = new ClientDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        HttpSession session = req.getSession(false);
        if (session == null || session.getAttribute("userId") == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required.");
            return;
        }

        String type = ValidationUtil.trimOrEmpty(req.getParameter("type"));
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null || (!"agreement".equals(type) && !"document".equals(type))) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid download request.");
            return;
        }

        String role = String.valueOf(session.getAttribute("role"));
        int userId = (Integer) session.getAttribute("userId");

        try {
            String relPath = null;
            String downloadName = null;

            if ("agreement".equals(type)) {
                Agreement a = agreementDAO.findById(id);
                if (a == null) {
                    JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Agreement not found.");
                    return;
                }
                if ("CLIENT".equals(role)) {
                    Client c = clientDAO.findByUserId(userId);
                    if (c == null || c.isBlocked() || a.getClientId() != c.getId()) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to download this agreement.");
                        return;
                    }
                } else if (!"OWNER".equals(role)) {
                    JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, "Access denied.");
                    return;
                }
                relPath = a.getFilePath();
                downloadName = a.getFileName();
            } else {
                Document d = documentDAO.findById(id);
                if (d == null) {
                    JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Document not found.");
                    return;
                }
                if ("CLIENT".equals(role)) {
                    Client c = clientDAO.findByUserId(userId);
                    if (c == null || c.isBlocked()) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, "Access denied.");
                        return;
                    }
                    boolean allowed = (d.getClientId() != null && d.getClientId().equals(c.getId()))
                        || (d.getClientId() == null && (d.getProjectId() == null || d.getProjectId().equals(c.getProjectId())));
                    if (!allowed) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, "You are not authorized to download this document.");
                        return;
                    }
                } else if (!"OWNER".equals(role)) {
                    JsonUtil.sendError(resp, HttpServletResponse.SC_FORBIDDEN, "Access denied.");
                    return;
                }
                relPath = d.getFilePath();
                downloadName = d.getFileName();
            }

            Path filePath = FileUploadUtil.resolveStoredFile(getServletContext(), relPath);
            if (filePath == null || !Files.exists(filePath)) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "File no longer exists on server.");
                return;
            }

            String mime = Files.probeContentType(filePath);
            resp.setContentType(mime != null ? mime : "application/octet-stream");
            resp.setHeader("Content-Disposition", "attachment; filename=\"" + downloadName.replace("\"", "_") + "\"");
            resp.setContentLengthLong(Files.size(filePath));

            try (OutputStream out = resp.getOutputStream()) {
                Files.copy(filePath, out);
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error during download.");
        }
    }
}
