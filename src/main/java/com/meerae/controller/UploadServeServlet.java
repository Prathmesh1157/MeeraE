package com.meerae.controller;

import com.meerae.util.FileUploadUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

/**
 * Serves public/media uploads (projects, blogs, complaints) from permanent storage.
 * Agreements and private documents are intentionally blocked here and must use DownloadServlet.
 */
@WebServlet("/uploads/*")
public class UploadServeServlet extends HttpServlet {
    private static final Set<String> ALLOWED_FOLDERS = Set.of("projects", "blogs", "complaints");

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        String pathInfo = req.getPathInfo();
        if (pathInfo == null || pathInfo.length() <= 1) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        String trimmed = pathInfo.startsWith("/") ? pathInfo.substring(1) : pathInfo;
        int slash = trimmed.indexOf('/');
        if (slash <= 0) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }
        String folder = trimmed.substring(0, slash);
        if (!ALLOWED_FOLDERS.contains(folder)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        Path filePath = FileUploadUtil.resolveStoredFile(getServletContext(), "uploads/" + trimmed);
        if (filePath == null || !Files.exists(filePath) || Files.isDirectory(filePath)) {
            resp.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        String mime = Files.probeContentType(filePath);
        resp.setContentType(mime != null ? mime : "application/octet-stream");
        resp.setContentLengthLong(Files.size(filePath));
        try (OutputStream out = resp.getOutputStream()) {
            Files.copy(filePath, out);
        }
    }
}
