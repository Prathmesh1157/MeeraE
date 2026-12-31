package com.meerae.util;

import java.util.regex.Pattern;

/**
 * Input validation and sanitization helpers.
 */
public final class ValidationUtil {
    private static final Pattern EMAIL_PATTERN =
        Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");
    private static final Pattern PHONE_PATTERN =
        Pattern.compile("^[+]?[0-9\\s()-]{7,20}$");
    private static final Pattern USERNAME_PATTERN =
        Pattern.compile("^[A-Za-z0-9_.-]{3,40}$");

    private ValidationUtil() {}

    public static String trimOrEmpty(String value) {
        return value == null ? "" : value.trim();
    }

    public static boolean isBlank(String value) {
        return value == null || value.trim().isEmpty();
    }

    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email.trim()).matches();
    }

    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone.trim()).matches();
    }

    public static boolean isValidUsername(String username) {
        return username != null && USERNAME_PATTERN.matcher(username.trim()).matches();
    }

    public static boolean isValidPassword(String password) {
        return password != null && password.length() >= 6 && password.length() <= 100;
    }

    public static Integer parsePositiveInt(String value) {
        if (isBlank(value)) return null;
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String toSlug(String title) {
        if (title == null) return "post-" + System.currentTimeMillis();
        String slug = title.toLowerCase()
            .replaceAll("[^a-z0-9\\s-]", "")
            .trim()
            .replaceAll("\\s+", "-")
            .replaceAll("-+", "-");
        return slug.isEmpty() ? "post-" + System.currentTimeMillis() : slug;
    }
}
