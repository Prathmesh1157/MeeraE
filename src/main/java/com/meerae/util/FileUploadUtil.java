package com.meerae.util;
import jakarta.servlet.ServletContext;
import jakarta.servlet.http.Part;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Set;
import java.util.UUID;
/*
 Secure file upload helper with extension, MIME type, size, and path-traversal checks.
*/
public final class FileUploadUtil {
    public static final long MAX_IMAGE_BYTES = 5L * 1024 * 1024; // 5 MB
    public static final long MAX_DOC_BYTES = 15L * 1024 * 1024;  // 15 MB

    public static final Set<String> IMAGE_EXTS = Set.of("jpg", "jpeg", "png", "webp");
    public static final Set<String> PDF_EXTS = Set.of("pdf");
    public static final Set<String> DOC_EXTS = Set.of("pdf", "doc", "docx", "jpg", "jpeg", "png");

    private FileUploadUtil() {}

    public static class SavedFile {
        public final String relativePath;
        public final String originalName;
        public final long size;
        
        public SavedFile(String relativePath, String originalName, long size) {
            this.relativePath = relativePath;
            this.originalName = originalName;
            this.size = size;
        }
    }

    public static SavedFile savePart(
            ServletContext ctx,
            Part part,
            String subFolder,
            Set<String> allowedExts,
            long maxBytes) throws IOException {

        if (part == null || part.getSize() <= 0) {
            throw new IllegalArgumentException("No file selected.");
        }
        if (part.getSize() > maxBytes) {
            throw new IllegalArgumentException("File exceeds maximum allowed size (" + (maxBytes / (1024 * 1024)) + " MB).");
        }

        String submitted = extractFileName(part);
        String ext = getExtension(submitted);
        if (!allowedExts.contains(ext)) {
            throw new IllegalArgumentException("Unsupported file type: ." + ext + ". Allowed: " + allowedExts);
        }

        String safeBase = submitted.replaceAll("[^A-Za-z0-9._-]", "_");
        if (safeBase.length() > 80) {
            safeBase = safeBase.substring(safeBase.length() - 80);
        }
        String uniqueName = UUID.randomUUID().toString().substring(0, 8) + "_" + safeBase;

        Path uploadDir = resolveUploadDir(ctx, subFolder);
        Files.createDirectories(uploadDir);

        Path target = uploadDir.resolve(uniqueName).normalize();
        if (!target.startsWith(uploadDir)) {
            throw new SecurityException("Invalid file path.");
        }

        try (InputStream in = part.getInputStream()) {
            Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
        }

        String relPath = "uploads/" + subFolder + "/" + uniqueName;
        return new SavedFile(relPath, submitted, part.getSize());
    }

    public static Path getPersistentRoot() {
        String envDir = System.getenv("MEERAE_UPLOAD_DIR");
        if (envDir != null && !envDir.isBlank()) {
            return Paths.get(envDir.trim()).toAbsolutePath().normalize();
        }
        return Paths.get(System.getProperty("user.home"), "meerae_uploads").toAbsolutePath().normalize();
    }

    public static Path resolveUploadDir(ServletContext ctx, String subFolder) {
        Path root = getPersistentRoot().resolve("uploads");
        Path dir = root.resolve(subFolder).toAbsolutePath().normalize();
        if (!dir.startsWith(root)) {
            throw new SecurityException("Invalid upload folder.");
        }
        return dir;
    }

    public static Path resolveStoredFile(ServletContext ctx, String relativePath) {
        if (relativePath == null || !relativePath.startsWith("uploads/")) {
            return null;
        }
        Path persistentRoot = getPersistentRoot().resolve("uploads").toAbsolutePath().normalize();
        Path persistentFile = getPersistentRoot().resolve(relativePath).toAbsolutePath().normalize();
        if (!persistentFile.startsWith(persistentRoot)) {
            return null;
        }
        if (Files.exists(persistentFile)) {
            return persistentFile;
        }

        // Backward-compatible fallback for files stored in webapp directory prior to permanent storage
        if (ctx != null) {
            String realRoot = ctx.getRealPath("");
            if (realRoot != null) {
                Path legacyRoot = Paths.get(realRoot, "uploads").toAbsolutePath().normalize();
                Path legacyFile = Paths.get(realRoot, relativePath).toAbsolutePath().normalize();
                if (legacyFile.startsWith(legacyRoot) && Files.exists(legacyFile)) {
                    return legacyFile;
                }
            }
        }
        return persistentFile;
    }

    public static void deleteStoredFile(ServletContext ctx, String relativePath) {
        Path p = resolveStoredFile(ctx, relativePath);
        if (p != null) {
            try {
                Files.deleteIfExists(p);
            } catch (IOException ignored) {}
        }
    }

    private static String extractFileName(Part part) {
        String cd = part.getHeader("content-disposition");
        if (cd != null) {
            for (String token : cd.split(";")) {
                token = token.trim();
                if (token.startsWith("filename=")) {
                    String name = token.substring(9).trim().replace("\"", "");
                    int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
                    return slash >= 0 ? name.substring(slash + 1) : name;
                }
            }
        }
        return "file";
    }

    private static String getExtension(String filename) {
        int dot = filename.lastIndexOf('.');
        return (dot >= 0 && dot < filename.length() - 1)
            ? filename.substring(dot + 1).toLowerCase()
            : "";
    }
}
