package com.meerae.controller;

import com.meerae.dao.BlogDAO;
import com.meerae.dao.EnquiryDAO;
import com.meerae.dao.ProjectDAO;
import com.meerae.model.Blog;
import com.meerae.model.Enquiry;
import com.meerae.model.Project;
import com.meerae.service.EmailService;
import com.meerae.util.JsonUtil;
import com.meerae.util.ValidationUtil;
import jakarta.servlet.annotation.MultipartConfig;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/public/*")
@MultipartConfig
public class PublicDataServlet extends HttpServlet {
    private final ProjectDAO projectDAO = new ProjectDAO();
    private final BlogDAO blogDAO = new BlogDAO();
    private final EnquiryDAO enquiryDAO = new EnquiryDAO();
    private final EmailService emailService = new EmailService();

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        try {
            if ("/projects".equals(path)) {
                Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
                if (id != null) {
                    Project p = projectDAO.findById(id);
                    if (p == null) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Project not found.");
                        return;
                    }
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(projectToMap(p)));
                } else {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Project p : projectDAO.findAll()) list.add(projectToMap(p));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
            } else if ("/blogs".equals(path)) {
                Integer id = ValidationUtil.parsePositiveInt(req.getParameter("id"));
                if (id != null) {
                    Blog b = blogDAO.findById(id);
                    if (b == null) {
                        JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Blog post not found.");
                        return;
                    }
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.mapToJson(blogToMap(b)));
                } else {
                    List<Map<String, Object>> list = new ArrayList<>();
                    for (Blog b : blogDAO.findAll()) list.add(blogToMap(b));
                    JsonUtil.sendJson(resp, HttpServletResponse.SC_OK, JsonUtil.listToJson(list));
                }
            } else {
                JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            }
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Database error loading public data.");
        }
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        req.setCharacterEncoding("UTF-8");
        String path = req.getPathInfo() == null ? "" : req.getPathInfo();
        if (!"/enquiry".equals(path)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_NOT_FOUND, "Endpoint not found.");
            return;
        }

        String fullName = ValidationUtil.trimOrEmpty(req.getParameter("fullName"));
        String email = ValidationUtil.trimOrEmpty(req.getParameter("email")).toLowerCase();
        String mobile = ValidationUtil.trimOrEmpty(req.getParameter("mobile"));
        String interestedProject = ValidationUtil.trimOrEmpty(req.getParameter("interestedProject"));
        String propertyType = ValidationUtil.trimOrEmpty(req.getParameter("propertyType"));
        String budgetRange = ValidationUtil.trimOrEmpty(req.getParameter("budgetRange"));
        String message = ValidationUtil.trimOrEmpty(req.getParameter("message"));

        if (ValidationUtil.isBlank(fullName) || !ValidationUtil.isValidEmail(email) || !ValidationUtil.isValidPhone(mobile)
                || ValidationUtil.isBlank(interestedProject) || ValidationUtil.isBlank(propertyType) || ValidationUtil.isBlank(budgetRange)) {
            JsonUtil.sendError(resp, HttpServletResponse.SC_BAD_REQUEST, "Please complete all required enquiry fields with valid details.");
            return;
        }

        Enquiry enq = new Enquiry();
        enq.setFullName(fullName);
        enq.setEmail(email);
        enq.setMobile(mobile);
        enq.setInterestedProject(interestedProject);
        enq.setPropertyType(propertyType);
        enq.setBudgetRange(budgetRange);
        enq.setMessage(message);

        try {
            int id = enquiryDAO.create(enq);
            emailService.sendEnquiryConfirmationEmail(enq.getEmail(), enq.getFullName(), enq.getInterestedProject());
            Map<String, Object> res = new LinkedHashMap<>();
            res.put("success", true);
            res.put("id", id);
            res.put("message", "Thank you, " + fullName + ". Your enquiry has been received by our private client advisory team.");
            JsonUtil.sendJson(resp, HttpServletResponse.SC_CREATED, JsonUtil.mapToJson(res));
        } catch (SQLException e) {
            e.printStackTrace();
            JsonUtil.sendError(resp, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to submit enquiry. Please try again.");
        }
    }

    public static Map<String, Object> projectToMap(Project p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("name", p.getName());
        m.put("location", p.getLocation());
        m.put("propertyType", p.getPropertyType());
        m.put("status", p.getStatus());
        m.put("priceRange", p.getPriceRange());
        m.put("areaSqft", p.getAreaSqft());
        m.put("shortDescription", p.getShortDescription());
        m.put("fullDescription", p.getFullDescription());
        m.put("imagePath", p.getImagePath());
        m.put("amenities", p.getAmenities());
        m.put("createdAt", p.getCreatedAt());
        return m;
    }

    public static Map<String, Object> blogToMap(Blog b) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", b.getId());
        m.put("title", b.getTitle());
        m.put("slug", b.getSlug());
        m.put("category", b.getCategory());
        m.put("shortDescription", b.getShortDescription());
        m.put("content", b.getContent());
        m.put("imagePath", b.getImagePath());
        m.put("authorName", b.getAuthorName());
        m.put("publishedDate", b.getPublishedDate());
        return m;
    }
}
