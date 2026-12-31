package com.meerae.filter;

import com.meerae.dao.ClientDAO;
import com.meerae.model.Client;
import com.meerae.util.JsonUtil;
import jakarta.servlet.*;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.sql.SQLException;

/**
 * Role-based security filter protecting Client and Owner dashboards and APIs.
 */
@WebFilter(urlPatterns = { "/client/*", "/owner/*", "/api/client/*", "/api/owner/*" })
public class AuthFilter implements Filter {
    private final ClientDAO clientDAO = new ClientDAO();

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        String path = req.getRequestURI().substring(req.getContextPath().length());
        boolean isApi = path.startsWith("/api/");
        HttpSession session = req.getSession(false);

        if (session == null || session.getAttribute("userId") == null || session.getAttribute("role") == null) {
            reject(req, resp, isApi, HttpServletResponse.SC_UNAUTHORIZED, "Authentication required. Please sign in.");
            return;
        }

        String role = String.valueOf(session.getAttribute("role"));
        int userId = (Integer) session.getAttribute("userId");

        if (path.startsWith("/owner/") || path.startsWith("/api/owner/")) {
            if (!"OWNER".equals(role)) {
                reject(req, resp, isApi, HttpServletResponse.SC_FORBIDDEN, "Owner authorization required.");
                return;
            }
        } else if (path.startsWith("/client/") || path.startsWith("/api/client/")) {
            if (!"CLIENT".equals(role)) {
                reject(req, resp, isApi, HttpServletResponse.SC_FORBIDDEN, "Client authorization required.");
                return;
            }
            try {
                Client c = clientDAO.findByUserId(userId);
                if (c != null && c.isBlocked()) {
                    session.invalidate();
                    reject(req, resp, isApi, HttpServletResponse.SC_FORBIDDEN, "Your account is currently blocked by the administrator.");
                    return;
                }
            } catch (SQLException e) {
                reject(req, resp, isApi, HttpServletResponse.SC_INTERNAL_SERVER_ERROR, "Unable to verify account status.");
                return;
            }
        }

        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        chain.doFilter(request, response);
    }

    private void reject(HttpServletRequest req, HttpServletResponse resp, boolean isApi, int status, String msg)
            throws IOException {
        if (isApi) {
            JsonUtil.sendError(resp, status, msg);
        } else {
            resp.sendRedirect(req.getContextPath() + "/login.html?error=" + (status == 403 ? "forbidden" : "auth"));
        }
    }
}
