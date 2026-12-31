package com.meerae.util;

import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.Collection;
import java.util.Map;
/**
 * Lightweight, zero-dependency JSON builder and HTTP response helper.
 */
public final class JsonUtil {
    private JsonUtil() {}

    public static void sendJson(HttpServletResponse resp, int status, String jsonBody) throws IOException {
        resp.setStatus(status);
        resp.setContentType("application/json");
        resp.setCharacterEncoding("UTF-8");
        resp.setHeader("Cache-Control", "no-store");
        try (PrintWriter out = resp.getWriter()) {
            out.print(jsonBody);
        }
    }

    public static void sendSuccess(HttpServletResponse resp, String message) throws IOException {
        sendJson(resp, HttpServletResponse.SC_OK,
            "{\"success\":true,\"message\":" + quote(message) + "}");
    }

    public static void sendError(HttpServletResponse resp, int status, String message) throws IOException {
        sendJson(resp, status,
            "{\"success\":false,\"message\":" + quote(message) + "}");
    }

    public static String quote(String s) {
        if (s == null) return "null";
        StringBuilder sb = new StringBuilder(s.length() + 4);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"' -> sb.append("\\\"");
                case '\\' -> sb.append("\\\\");
                case '\b' -> sb.append("\\b");
                case '\f' -> sb.append("\\f");
                case '\n' -> sb.append("\\n");
                case '\r' -> sb.append("\\r");
                case '\t' -> sb.append("\\t");
                default -> {
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    public static String toJsonValue(Object v) {
        if (v == null) return "null";
        if (v instanceof Boolean || v instanceof Number) return v.toString();
        if (v instanceof Timestamp ts) return quote(ts.toInstant().toString());
        if (v instanceof Date d) return quote(d.toString());
        if (v instanceof Map<?, ?> m) return mapToJson(m);
        if (v instanceof Collection<?> c) return listToJson(c);
        return quote(v.toString());
    }

    public static String mapToJson(Map<?, ?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?, ?> entry : map.entrySet()) {
            if (!first) sb.append(',');
            first = false;
            sb.append(quote(String.valueOf(entry.getKey()))).append(':').append(toJsonValue(entry.getValue()));
        }
        sb.append('}');
        return sb.toString();
    }

    public static String listToJson(Collection<?> items) {
        StringBuilder sb = new StringBuilder("[");
        boolean first = true;
        for (Object item : items) {
            if (!first) sb.append(',');
            first = false;
            sb.append(toJsonValue(item));
        }
        sb.append(']');
        return sb.toString();
    }
}
