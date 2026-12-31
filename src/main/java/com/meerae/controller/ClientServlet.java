package com.meerae.controller;

import com.meerae.dao.*;
import com.meerae.model.*;
import com.meerae.util.FileUploadUtil;
import com.meerae.util.JsonUtil;
import com.meerae.util.PasswordUtil;
import com.meerae.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.SQLException;
import java.util.*;

@WebServlet("/api/client/*")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 5 * 1024 * 1024,
    maxRequestSize = 20 * 1024 * 1024
)
public class ClientServlet extends HttpServlet {
    private final ClientDAO clientDAO = new ClientDAO();
    private final UserDAO userDAO = new UserDAO();
    private final AgreementDAO agreementDAO = new AgreementDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();
    private final ComplaintDAO complaintDAO = new ComplaintDAO();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession(false);
        int userId = (Integer) session.getAttribute("userId");

        try {
            Client client = clientDAO.findByUserId(userId);
            if (client == null) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Client profile not found.");
                return;
            }

            switch (path) {
                case "/overview" -> sendOverview(resp, client);
                case "/profile" -> JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(clientToMap(client)));
                case "/agreements" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Agreement a : agreementDAO.findByClientId(client.getId())) list.add(agreementToMap(a));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/documents" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Document d : documentDAO.findForClient(client.getId(), client.getProjectId())) list.add(documentToMap(d));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/complaints" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Complaint c : complaintDAO.findByClientId(client.getId())) list.add(complaintToMap(c));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                default -> JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException, ServletException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession(false);
        int userId = (Integer) session.getAttribute("userId");

        try {
            Client client = clientDAO.findByUserId(userId);
            if (client == null) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Client profile not found.");
                return;
            }

            switch (path) {
                case "/profile" -> updateProfile(req, resp, session, userId);
                case "/complaints" -> submitComplaint(req, resp, client);
                default -> JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error.");
        }
    }

    private void sendOverview(HttpServletResponse resp, Client client) throws SQLException, IOException {
        List<Agreement> agreements = agreementDAO.findByClientId(client.getId());
        List<Document> docs = documentDAO.findForClient(client.getId(), client.getProjectId());
        List<Complaint> complaints = complaintDAO.findByClientId(client.getId());

        long pendingCount = complaints.stream().filter(c -> "Pending".equals(c.getStatus()) || "In Progress".equals(c.getStatus())).count();
        String agreementStatus = agreements.isEmpty() ? "Pending Allocation" : agreements.get(0).getStatus();

        List<Map<String, Object>> updates = new ArrayList<>();
        if (!agreements.isEmpty()) {
            Agreement latest = agreements.get(0);
            Map<String, Object> u = new LinkedHashMap<>();
            u.put("type", "Agreement");
            u.put("title", latest.getTitle() + " (" + latest.getStatus() + ")");
            u.put("date", latest.getUploadDate());
            updates.add(u);
        }
        if (!complaints.isEmpty()) {
            Complaint latest = complaints.get(0);
            Map<String, Object> u = new LinkedHashMap<>();
            u.put("type", "Complaint");
            u.put("title", latest.getTitle() + " — " + latest.getStatus());
            u.put("date", latest.getUpdatedAt());
            updates.add(u);
        }
        if (!docs.isEmpty()) {
            Document latest = docs.get(0);
            Map<String, Object> u = new LinkedHashMap<>();
            u.put("type", "Document");
            u.put("title", latest.getTitle() + " uploaded");
            u.put("date", latest.getUploadDate());
            updates.add(u);
        }

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("client", clientToMap(client));
        data.put("agreementsCount", agreements.size());
        data.put("agreementStatus", agreementStatus);
        data.put("documentsCount", docs.size());
        data.put("complaintsCount", complaints.size());
        data.put("openComplaintsCount", pendingCount);
        data.put("recentUpdates", updates);
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(data));
    }

    private void updateProfile(HttpServletRequest req, HttpServletResponse resp, HttpSession session, int userId)
            throws SQLException, IOException {
        String fullName = ValidationUtil.trimOrEmpty(req.getParameter("fullName"));
        String phone = ValidationUtil.trimOrEmpty(req.getParameter("phone"));
        String address = ValidationUtil.trimOrEmpty(req.getParameter("address"));
        String newPassword = req.getParameter("newPassword");

        if (ValidationUtil.isBlank(fullName) || !ValidationUtil.isValidPhone(phone)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Valid full name and phone number are required.");
            return;
        }

        clientDAO.updateProfile(userId, fullName, phone, address);
        session.setAttribute("fullName", fullName);

        if (!ValidationUtil.isBlank(newPassword)) {
            if (!ValidationUtil.isValidPassword(newPassword)) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "New password must be at least 6 characters.");
                return;
            }
            userDAO.updatePassword(userId, PasswordUtil.hashPassword(newPassword));
        }

        JsonUtil.sendSuccess(resp, "Profile updated successfully.");
    }

    private void submitComplaint(HttpServletRequest req, HttpServletResponse resp, Client client)
            throws IOException, ServletException, SQLException {
        String title = ValidationUtil.trimOrEmpty(req.getParameter("title"));
        String description = ValidationUtil.trimOrEmpty(req.getParameter("description"));

        if (ValidationUtil.isBlank(title) || ValidationUtil.isBlank(description)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Complaint title and description are required.");
            return;
        }

        List<ComplaintImage> images = new ArrayList<>();
        try {
            for (Part part : req.getParts()) {
                if ("images".equals(part.getName()) && part.getSize() > 0) {
                    FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
                        getServletContext(), part, "complaints", FileUploadUtil.IMAGE_EXTS, FileUploadUtil.MAX_IMAGE_BYTES
                    );
                    ComplaintImage img = new ComplaintImage();
                    img.setImagePath(saved.relativePath);
                    img.setFileName(saved.originalName);
                    images.add(img);
                }
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
            return;
        }

        Complaint c = new Complaint();
        c.setClientId(client.getId());
        c.setTitle(title);
        c.setDescription(description);
        int id = complaintDAO.create(c, images);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("success", true);
        res.put("id", id);
        res.put("message", "Complaint submitted successfully. Our concierge team will review it shortly.");
        JsonUtil.sendJson(resp, HttpServletResponse.SC_CREATED, JsonUtil.mapToJson(res));
    }

    public static Map<String, Object> clientToMap(Client c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("userId", c.getUserId());
        m.put("username", c.getUsername());
        m.put("email", c.getEmail());
        m.put("fullName", c.getFullName());
        m.put("phone", c.getPhone());
        m.put("address", c.getAddress());
        m.put("projectId", c.getProjectId());
        m.put("projectName", c.getProjectName());
        m.put("unitNumber", c.getUnitNumber());
        m.put("blocked", c.isBlocked());
        m.put("createdAt", c.getCreatedAt());
        return m;
    }

    public static Map<String, Object> agreementToMap(Agreement a) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", a.getId());
        m.put("clientId", a.getClientId());
        m.put("clientName", a.getClientName());
        m.put("projectId", a.getProjectId());
        m.put("projectName", a.getProjectName());
        m.put("title", a.getTitle());
        m.put("description", a.getDescription());
        m.put("fileName", a.getFileName());
        m.put("fileSize", a.getFileSize());
        m.put("status", a.getStatus());
        m.put("uploadDate", a.getUploadDate());
        return m;
    }

    public static Map<String, Object> documentToMap(Document d) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", d.getId());
        m.put("clientId", d.getClientId());
        m.put("clientName", d.getClientName());
        m.put("projectId", d.getProjectId());
        m.put("projectName", d.getProjectName());
        m.put("title", d.getTitle());
        m.put("category", d.getCategory());
        m.put("description", d.getDescription());
        m.put("fileName", d.getFileName());
        m.put("fileSize", d.getFileSize());
        m.put("uploadDate", d.getUploadDate());
        return m;
    }

    public static Map<String, Object> complaintToMap(Complaint c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("clientId", c.getClientId());
        m.put("clientName", c.getClientName());
        m.put("clientEmail", c.getClientEmail());
        m.put("projectName", c.getProjectName());
        m.put("title", c.getTitle());
        m.put("description", c.getDescription());
        m.put("status", c.getStatus());
        m.put("ownerResponse", c.getOwnerResponse());
        m.put("createdAt", c.getCreatedAt());
        m.put("updatedAt", c.getUpdatedAt());
        List<Map<String, Object>> imgs = new ArrayList<>();
        for (ComplaintImage img : c.getImages()) {
            Map<String, Object> im = new LinkedHashMap<>();
            im.put("id", img.getId());
            im.put("imagePath", img.getImagePath());
            im.put("fileName", img.getFileName());
            imgs.add(im);
        }
        m.put("images", imgs);
        return m;
    }
}
