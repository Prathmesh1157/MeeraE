package com.meerae.controller;

import com.meerae.dao.*;
import com.meerae.model.*;
import com.meerae.service.EmailService;
import com.meerae.util.FileUploadUtil;
import com.meerae.util.JsonUtil;
import com.meerae.util.PasswordUtil;
import com.meerae.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.*;
import java.io.IOException;
import java.sql.Date;
import java.sql.SQLException;
import java.util.*;

@WebServlet("/api/owner/*")
@MultipartConfig(
    fileSizeThreshold = 1024 * 1024,
    maxFileSize = 15 * 1024 * 1024,
    maxRequestSize = 30 * 1024 * 1024
)
public class OwnerServlet extends HttpServlet {
    private final ClientDAO clientDAO = new ClientDAO();
    private final OwnerDAO ownerDAO = new OwnerDAO();
    private final UserDAO userDAO = new UserDAO();
    private final ProjectDAO projectDAO = new ProjectDAO();
    private final AgreementDAO agreementDAO = new AgreementDAO();
    private final ComplaintDAO complaintDAO = new ComplaintDAO();
    private final EnquiryDAO enquiryDAO = new EnquiryDAO();
    private final DocumentDAO documentDAO = new DocumentDAO();
    private final BlogDAO blogDAO = new BlogDAO();
    private final EmailService emailService = new EmailService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        HttpSession session = req.getSession(false);
        int userId = (Integer) session.getAttribute("userId");

        try {
            switch (path) {
                case "/overview" -> sendOverview(resp);
                case "/clients" -> {
                    String q = req.getParameter("search");
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Client c : clientDAO.findAll(q)) list.add(ClientServlet.clientToMap(c));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/projects" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Project p : projectDAO.findAll()) list.add(PublicDataServlet.projectToMap(p));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/agreements" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Agreement a : agreementDAO.findAll()) list.add(ClientServlet.agreementToMap(a));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/complaints" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Complaint c : complaintDAO.findAll()) list.add(ClientServlet.complaintToMap(c));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/enquiries" -> {
                    String q = req.getParameter("search");
                    String status = req.getParameter("status");
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Enquiry e : enquiryDAO.findAll(q, status)) list.add(enquiryToMap(e));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/documents" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Document d : documentDAO.findAll()) list.add(ClientServlet.documentToMap(d));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/blogs" -> {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Blog b : blogDAO.findAll()) list.add(PublicDataServlet.blogToMap(b));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
                case "/profile" -> {
                    Owner o = ownerDAO.findByUserId(userId);
                    if (o == null) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Owner profile not found.");
                        return;
                    }
                    Map<String, Object> m = new LinkedHashMap<>();
                    m.put("id", o.getId());
                    m.put("username", o.getUsername());
                    m.put("email", o.getEmail());
                    m.put("fullName", o.getFullName());
                    m.put("phone", o.getPhone());
                    m.put("designation", o.getDesignation());
                    m.put("bio", o.getBio());
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(m));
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
            switch (path) {
                case "/clients/toggle-block" -> toggleClientBlock(req, resp);
                case "/clients/assign-project" -> assignClientProject(req, resp);
                case "/projects/save" -> saveProject(req, resp);
                case "/projects/delete" -> deleteProject(req, resp);
                case "/agreements/upload" -> uploadAgreement(req, resp, userId);
                case "/agreements/delete" -> deleteAgreement(req, resp);
                case "/complaints/update" -> updateComplaint(req, resp);
                case "/enquiries/update" -> updateEnquiry(req, resp);
                case "/documents/upload" -> uploadDocument(req, resp, userId);
                case "/documents/delete" -> deleteDocument(req, resp);
                case "/blogs/save" -> saveBlog(req, resp);
                case "/blogs/delete" -> deleteBlog(req, resp);
                case "/announcements/send" -> sendAnnouncement(req, resp);
                case "/profile" -> updateProfile(req, resp, session, userId);
                default -> JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            }
        } catch (IllegalArgumentException | SecurityException ex) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, ex.getMessage());
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error: " + e.getMessage());
        }
    }

    private void sendOverview(HttpServletResponse resp) throws SQLException, IOException {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("totalClients", clientDAO.countAll());
        m.put("totalProjects", projectDAO.countAll());
        m.put("totalAgreements", agreementDAO.countAll());
        m.put("pendingComplaints", complaintDAO.countByStatus("Pending"));
        m.put("inProgressComplaints", complaintDAO.countByStatus("In Progress"));
        m.put("resolvedComplaints", complaintDAO.countByStatus("Resolved"));
        m.put("rejectedComplaints", complaintDAO.countByStatus("Rejected"));
        m.put("newEnquiries", enquiryDAO.countByStatus("New"));
        m.put("contactedEnquiries", enquiryDAO.countByStatus("Contacted"));
        m.put("visitEnquiries", enquiryDAO.countByStatus("Site Visit Scheduled"));
        m.put("closedEnquiries", enquiryDAO.countByStatus("Closed"));
        m.put("totalEnquiries", enquiryDAO.countByStatus(null));
        JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(m));
    }

    private void toggleClientBlock(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer clientId = ValidationUtil.parsePositiveInt(req.getParameter("clientId"));
        boolean blocked = Boolean.parseBoolean(req.getParameter("blocked"));
        if (clientId == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid client ID.");
            return;
        }
        clientDAO.setBlocked(clientId, blocked);
        Client client = clientDAO.findById(clientId);
        if (client != null) {
            emailService.sendAccountStatusEmail(client.getEmail(), client.getFullName(), blocked);
        }
        JsonUtil.sendSuccess(resp, blocked ? "Client account blocked." : "Client account unblocked.");
    }

    private void assignClientProject(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer clientId = ValidationUtil.parsePositiveInt(req.getParameter("clientId"));
        Integer projectId = ValidationUtil.parsePositiveInt(req.getParameter("projectId"));
        String unitNumber = ValidationUtil.trimOrEmpty(req.getParameter("unitNumber"));
        if (clientId == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid client ID.");
            return;
        }
        clientDAO.updateProjectAssignment(clientId, projectId, unitNumber);
        Client client = clientDAO.findById(clientId);
        if (client != null) {
            emailService.sendProjectAssignmentEmail(client.getEmail(), client.getFullName(), client.getProjectName(), client.getUnitNumber());
        }
        JsonUtil.sendSuccess(resp, "Client residence assignment updated.");
    }

    private void saveProject(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException, ServletException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        String name = ValidationUtil.trimOrEmpty(req.getParameter("name"));
        String location = ValidationUtil.trimOrEmpty(req.getParameter("location"));
        String propertyType = ValidationUtil.trimOrEmpty(req.getParameter("propertyType"));
        String status = ValidationUtil.trimOrEmpty(req.getParameter("status"));
        String priceRange = ValidationUtil.trimOrEmpty(req.getParameter("priceRange"));
        String areaSqft = ValidationUtil.trimOrEmpty(req.getParameter("areaSqft"));
        String shortDesc = ValidationUtil.trimOrEmpty(req.getParameter("shortDescription"));
        String fullDesc = ValidationUtil.trimOrEmpty(req.getParameter("fullDescription"));
        String amenities = ValidationUtil.trimOrEmpty(req.getParameter("amenities"));
        String imageUrl = ValidationUtil.trimOrEmpty(req.getParameter("imageUrl"));

        if (ValidationUtil.isBlank(name) || ValidationUtil.isBlank(location) || ValidationUtil.isBlank(propertyType) || ValidationUtil.isBlank(shortDesc)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Name, location, property type, and short description are required.");
            return;
        }

        String imagePath = imageUrl;
        Part imgPart = null;
        try {
            imgPart = req.getPart("imageFile");
        } catch (Exception ignored) {}

        if (imgPart != null && imgPart.getSize() > 0) {
            FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
                getServletContext(), imgPart, "projects", FileUploadUtil.IMAGE_EXTS, FileUploadUtil.MAX_IMAGE_BYTES
            );
            imagePath = saved.relativePath;
        }

        Project p = id != null ? projectDAO.findById(id) : new Project();
        if (id != null && p == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Project not found.");
            return;
        }
        p.setName(name);
        p.setLocation(location);
        p.setPropertyType(propertyType);
        p.setStatus(status.isEmpty() ? "Ongoing" : status);
        p.setPriceRange(priceRange.isEmpty() ? "On Request" : priceRange);
        p.setAreaSqft(areaSqft);
        p.setShortDescription(shortDesc);
        p.setFullDescription(fullDesc.isEmpty() ? shortDesc : fullDesc);
        p.setAmenities(amenities);
        if (!imagePath.isEmpty()) {
            p.setImagePath(imagePath);
        } else if (p.getImagePath() == null || p.getImagePath().isEmpty()) {
            p.setImagePath("https://images.unsplash.com/photo-1600596542815-ffad4c1539a9?auto=format&fit=crop&w=1200&q=80");
        }

        if (id == null) {
            projectDAO.create(p);
            JsonUtil.sendSuccess(resp, "Project created successfully.");
        } else {
            projectDAO.update(p);
            for (Client c : clientDAO.findByProjectId(p.getId())) {
                emailService.sendPropertyUpdatedEmail(c.getEmail(), c.getFullName(), p.getName(), p.getStatus(), p.getLocation());
            }
            JsonUtil.sendSuccess(resp, "Project updated successfully.");
        }
    }

    private void deleteProject(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid project ID.");
            return;
        }
        Project p = projectDAO.findById(id);
        if (p != null) {
            FileUploadUtil.deleteStoredFile(getServletContext(), p.getImagePath());
            projectDAO.delete(id);
        }
        JsonUtil.sendSuccess(resp, "Project deleted.");
    }

    private void uploadAgreement(HttpServletRequest req, HttpServletResponse resp, int userId)
            throws SQLException, IOException, ServletException {
        Integer replaceId = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        Integer clientId = ValidationUtil.parsePositiveInt(req.getParameter("clientId"));
        Integer projectId = ValidationUtil.parsePositiveInt(req.getParameter("projectId"));
        String title = ValidationUtil.trimOrEmpty(req.getParameter("title"));
        String description = ValidationUtil.trimOrEmpty(req.getParameter("description"));
        String status = ValidationUtil.trimOrEmpty(req.getParameter("status"));

        if (ValidationUtil.isBlank(title)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Agreement title is required.");
            return;
        }

        Part pdfPart = req.getPart("pdfFile");
        if (replaceId != null) {
            Agreement existing = agreementDAO.findById(replaceId);
            if (existing == null) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Agreement not found.");
                return;
            }
            existing.setTitle(title);
            existing.setDescription(description);
            existing.setStatus(status.isEmpty() ? existing.getStatus() : status);
            if (pdfPart != null && pdfPart.getSize() > 0) {
                FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
                    getServletContext(), pdfPart, "agreements", FileUploadUtil.PDF_EXTS, FileUploadUtil.MAX_DOC_BYTES
                );
                FileUploadUtil.deleteStoredFile(getServletContext(), existing.getFilePath());
                existing.setFilePath(saved.relativePath);
                existing.setFileName(saved.originalName);
                existing.setFileSize(saved.size);
            }
            agreementDAO.update(existing);
            Client client = clientDAO.findById(existing.getClientId());
            if (client != null) {
                emailService.sendAgreementUploadedEmail(client.getEmail(), client.getFullName(), existing.getTitle(), existing.getFileName(), true);
            }
            JsonUtil.sendSuccess(resp, "Agreement updated successfully.");
            return;
        }

        if (clientId == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please select a client for this agreement.");
            return;
        }
        FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
            getServletContext(), pdfPart, "agreements", FileUploadUtil.PDF_EXTS, FileUploadUtil.MAX_DOC_BYTES
        );

        Agreement a = new Agreement();
        a.setClientId(clientId);
        a.setProjectId(projectId);
        a.setTitle(title);
        a.setDescription(description);
        a.setFilePath(saved.relativePath);
        a.setFileName(saved.originalName);
        a.setFileSize(saved.size);
        a.setStatus(status.isEmpty() ? "Active" : status);
        a.setUploadedBy(userId);
        agreementDAO.create(a);
        Client client = clientDAO.findById(clientId);
        if (client != null) {
            emailService.sendAgreementUploadedEmail(client.getEmail(), client.getFullName(), a.getTitle(), a.getFileName(), false);
        }
        JsonUtil.sendSuccess(resp, "Agreement uploaded and published to client portal.");
    }

    private void deleteAgreement(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid agreement ID.");
            return;
        }
        Agreement a = agreementDAO.findById(id);
        if (a != null) {
            FileUploadUtil.deleteStoredFile(getServletContext(), a.getFilePath());
            agreementDAO.delete(id);
        }
        JsonUtil.sendSuccess(resp, "Agreement deleted.");
    }

    private void updateComplaint(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        String status = ValidationUtil.trimOrEmpty(req.getParameter("status"));
        String ownerResponse = ValidationUtil.trimOrEmpty(req.getParameter("ownerResponse"));
        Set<String> validStatuses = Set.of("Pending", "In Progress", "Resolved", "Rejected");

        if (id == null || !validStatuses.contains(status)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Valid complaint ID and status are required.");
            return;
        }
        complaintDAO.updateStatusAndResponse(id, status, ownerResponse);
        Complaint cmp = complaintDAO.findById(id);
        if (cmp != null) {
            emailService.sendComplaintResponseEmail(cmp.getClientEmail(), cmp.getClientName(), cmp.getTitle(), status, ownerResponse);
        }
        JsonUtil.sendSuccess(resp, "Complaint status updated.");
    }

    private void updateEnquiry(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        String status = ValidationUtil.trimOrEmpty(req.getParameter("status"));
        Set<String> validStatuses = Set.of("New", "Contacted", "Site Visit Scheduled", "Closed");

        if (id == null || !validStatuses.contains(status)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Valid enquiry ID and status are required.");
            return;
        }
        enquiryDAO.updateStatus(id, status);
        JsonUtil.sendSuccess(resp, "Enquiry status updated.");
    }

    private void uploadDocument(HttpServletRequest req, HttpServletResponse resp, int userId)
            throws SQLException, IOException, ServletException {
        Integer clientId = ValidationUtil.parsePositiveInt(req.getParameter("clientId"));
        Integer projectId = ValidationUtil.parsePositiveInt(req.getParameter("projectId"));
        String title = ValidationUtil.trimOrEmpty(req.getParameter("title"));
        String category = ValidationUtil.trimOrEmpty(req.getParameter("category"));
        String description = ValidationUtil.trimOrEmpty(req.getParameter("description"));

        if (ValidationUtil.isBlank(title)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Document title is required.");
            return;
        }
        Part docPart = req.getPart("docFile");
        FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
            getServletContext(), docPart, "documents", FileUploadUtil.DOC_EXTS, FileUploadUtil.MAX_DOC_BYTES
        );

        Document d = new Document();
        d.setClientId(clientId);
        d.setProjectId(projectId);
        d.setTitle(title);
        d.setCategory(category.isEmpty() ? "Property Document" : category);
        d.setDescription(description);
        d.setFilePath(saved.relativePath);
        d.setFileName(saved.originalName);
        d.setFileSize(saved.size);
        d.setUploadedBy(userId);
        documentDAO.create(d);
        notifyClientsForDocument(d);
        JsonUtil.sendSuccess(resp, "Document uploaded successfully.");
    }

    private void deleteDocument(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid document ID.");
            return;
        }
        Document d = documentDAO.findById(id);
        if (d != null) {
            FileUploadUtil.deleteStoredFile(getServletContext(), d.getFilePath());
            documentDAO.delete(id);
        }
        JsonUtil.sendSuccess(resp, "Document deleted.");
    }

    private void saveBlog(HttpServletRequest req, HttpServletResponse resp)
            throws SQLException, IOException, ServletException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        String title = ValidationUtil.trimOrEmpty(req.getParameter("title"));
        String category = ValidationUtil.trimOrEmpty(req.getParameter("category"));
        String shortDesc = ValidationUtil.trimOrEmpty(req.getParameter("shortDescription"));
        String content = ValidationUtil.trimOrEmpty(req.getParameter("content"));
        String author = ValidationUtil.trimOrEmpty(req.getParameter("authorName"));
        String pubDateStr = ValidationUtil.trimOrEmpty(req.getParameter("publishedDate"));
        String imageUrl = ValidationUtil.trimOrEmpty(req.getParameter("imageUrl"));

        if (ValidationUtil.isBlank(title) || ValidationUtil.isBlank(shortDesc) || ValidationUtil.isBlank(content)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Title, short description, and content are required.");
            return;
        }

        String imagePath = imageUrl;
        Part imgPart = null;
        try {
            imgPart = req.getPart("imageFile");
        } catch (Exception ignored) {}

        if (imgPart != null && imgPart.getSize() > 0) {
            FileUploadUtil.SavedFile saved = FileUploadUtil.savePart(
                getServletContext(), imgPart, "blogs", FileUploadUtil.IMAGE_EXTS, FileUploadUtil.MAX_IMAGE_BYTES
            );
            imagePath = saved.relativePath;
        }

        Blog b = id != null ? blogDAO.findById(id) : new Blog();
        if (id != null && b == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Blog post not found.");
            return;
        }
        b.setTitle(title);
        if (id == null) {
            b.setSlug(ValidationUtil.toSlug(title) + "-" + (System.currentTimeMillis() % 10000));
        }
        b.setCategory(category.isEmpty() ? "Company News" : category);
        b.setShortDescription(shortDesc);
        b.setContent(content);
        b.setAuthorName(author.isEmpty() ? "MeeraE Editorial" : author);
        b.setPublishedDate(pubDateStr.isEmpty() ? new Date(System.currentTimeMillis()) : Date.valueOf(pubDateStr));
        if (!imagePath.isEmpty()) {
            b.setImagePath(imagePath);
        } else if (b.getImagePath() == null || b.getImagePath().isEmpty()) {
            b.setImagePath("https://images.unsplash.com/photo-1600210492486-724fe5c67fb0?auto=format&fit=crop&w=1000&q=80");
        }

        if (id == null) {
            blogDAO.create(b);
            JsonUtil.sendSuccess(resp, "Blog post published.");
        } else {
            blogDAO.update(b);
            JsonUtil.sendSuccess(resp, "Blog post updated.");
        }
    }

    private void deleteBlog(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
        if (id == null) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Invalid blog ID.");
            return;
        }
        Blog b = blogDAO.findById(id);
        if (b != null) {
            FileUploadUtil.deleteStoredFile(getServletContext(), b.getImagePath());
            blogDAO.delete(id);
        }
        JsonUtil.sendSuccess(resp, "Blog post deleted.");
    }

    private void updateProfile(HttpServletRequest req, HttpServletResponse resp, HttpSession session, int userId)
            throws SQLException, IOException {
        String fullName = ValidationUtil.trimOrEmpty(req.getParameter("fullName"));
        String phone = ValidationUtil.trimOrEmpty(req.getParameter("phone"));
        String designation = ValidationUtil.trimOrEmpty(req.getParameter("designation"));
        String bio = ValidationUtil.trimOrEmpty(req.getParameter("bio"));
        String newPassword = req.getParameter("newPassword");

        if (ValidationUtil.isBlank(fullName) || !ValidationUtil.isValidPhone(phone)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Valid full name and phone number are required.");
            return;
        }
        ownerDAO.updateProfile(userId, fullName, phone, designation, bio);
        session.setAttribute("fullName", fullName);

        if (!ValidationUtil.isBlank(newPassword)) {
            if (!ValidationUtil.isValidPassword(newPassword)) {
                JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Password must be at least 6 characters.");
                return;
            }
            userDAO.updatePassword(userId, PasswordUtil.hashPassword(newPassword));
        }
        JsonUtil.sendSuccess(resp, "Owner profile updated.");
    }

    private void notifyClientsForDocument(Document d) throws SQLException {
        if (d.getClientId() != null) {
            Client c = clientDAO.findById(d.getClientId());
            if (c != null) {
                emailService.sendDocumentUploadedEmail(c.getEmail(), c.getFullName(), d.getTitle(), d.getCategory(), d.getFileName());
            }
            return;
        }
        List<Client> targets = d.getProjectId() != null
                ? clientDAO.findByProjectId(d.getProjectId())
                : clientDAO.findAllActiveUnblocked();
        for (Client c : targets) {
            emailService.sendDocumentUploadedEmail(c.getEmail(), c.getFullName(), d.getTitle(), d.getCategory(), d.getFileName());
        }
    }

    private void sendAnnouncement(HttpServletRequest req, HttpServletResponse resp) throws SQLException, IOException {
        String subject = ValidationUtil.trimOrEmpty(req.getParameter("subject"));
        String message = ValidationUtil.trimOrEmpty(req.getParameter("message"));
        String[] clientIdsParam = req.getParameterValues("clientIds");

        if (ValidationUtil.isBlank(subject) || ValidationUtil.isBlank(message)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Announcement subject and message are required.");
            return;
        }

        List<Client> recipients = new ArrayList<>();
        if (clientIdsParam != null && clientIdsParam.length > 0) {
            for (String rawId : clientIdsParam) {
                Integer cid = ValidationUtil.parsePositiveInt(rawId);
                if (cid != null) {
                    Client c = clientDAO.findById(cid);
                    if (c != null) recipients.add(c);
                }
            }
        } else {
            recipients = clientDAO.findAllActiveUnblocked();
        }

        for (Client c : recipients) {
            emailService.sendAnnouncementEmail(c.getEmail(), c.getFullName(), subject, message);
        }
        JsonUtil.sendSuccess(resp, "Announcement queued for " + recipients.size() + " client(s).");
    }

    private Map<String, Object> enquiryToMap(Enquiry e) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", e.getId());
        m.put("fullName", e.getFullName());
        m.put("email", e.getEmail());
        m.put("mobile", e.getMobile());
        m.put("interestedProject", e.getInterestedProject());
        m.put("propertyType", e.getPropertyType());
        m.put("budgetRange", e.getBudgetRange());
        m.put("message", e.getMessage());
        m.put("status", e.getStatus());
        m.put("createdAt", e.getCreatedAt());
        return m;
    }
}
