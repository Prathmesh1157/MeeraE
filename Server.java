import com.sun.net.httpserver.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.sql.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class Server {
    static final String DB_URL = env("DB_URL", "jdbc:mysql://localhost:3306/authapp");
    static final String DB_USER = env("DB_USER", "root");
    static final String DB_PASSWORD = env("DB_PASSWORD", "");
    static final SecureRandom RANDOM = new SecureRandom();
    static final HexFormat HEX = HexFormat.of();

    public static void main(String[] args) throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 8080), 0);
        server.createContext("/", Server::handle);
        server.start();
        System.out.println("Open http://localhost:8080");
    }

    static void handle(HttpExchange ex) throws IOException {
        String path = ex.getRequestURI().getPath();
        String method = ex.getRequestMethod();
        try (ex) {
            try {
                if (method.equals("POST") && path.equals("/api/signup"))
                    signUp(ex);
                else if (method.equals("POST") && path.equals("/api/password"))
                    changePassword(ex);
                else if (method.equals("POST") && path.equals("/api/signin"))
                    signIn(ex);
                else if (method.equals("POST") && path.equals("/api/signout"))
                    signOut(ex);
                else if (method.equals("GET") && path.equals("/api/me"))
                    me(ex);
                else if (method.equals("GET"))
                    page(ex, path);
                else
                    text(ex, 405, "Method not allowed");
            } catch (SQLIntegrityConstraintViolationException e) {
                text(ex, 409, "That email or phone number is already registered.");
            } catch (Exception e) {
                e.printStackTrace();
                text(ex, 500, "Something went wrong on the server. Try again.");
            }
        }
    }

    static void signUp(HttpExchange ex) throws Exception {
        Map<String, String> f = form(ex);
        String name = f.getOrDefault("name", "").trim();
        String email = f.getOrDefault("email", "").trim().toLowerCase();
        String phone = f.getOrDefault("phone", "").trim();
        String gender = f.getOrDefault("gender", "");
        String password = f.getOrDefault("password", "");
        LocalDate birth;
        try {
            birth = LocalDate.parse(f.getOrDefault("birthdate", ""));
        } catch (DateTimeParseException e) {
            text(ex, 400, "Enter your birthdate.");
            return;
        }
        String error = null;
        if (name.isEmpty() || name.length() > 100)
            error = "Enter your full name.";
        else if (birth.isAfter(LocalDate.now()) || birth.getYear() < 1900)
            error = "Enter a real birthdate.";
        else if (!List.of("Female", "Male", "Other").contains(gender))
            error = "Choose a gender.";
        else if (!email.contains("@") || email.length() > 190)
            error = "Enter a valid email.";
        else if (!phone.matches("\\+?[0-9]{10,15}"))
            error = "Enter a phone number with 10 to 15 digits.";
        else if (password.length() < 8)
            error = "Use a password of 8 or more characters.";
        else if (!password.equals(f.get("confirm")))
            error = "The passwords do not match.";
        if (error != null) {
            text(ex, 400, error);
            return;
        }
        try (Connection db = db();
                PreparedStatement q = db.prepareStatement(
                        "INSERT INTO users(name, birthdate, gender, email, phone, password_hash) VALUES (?,?,?,?,?,?)")) {
            q.setString(1, name);
            q.setString(2, birth.toString());
            q.setString(3, gender);
            q.setString(4, email);
            q.setString(5, phone);
            q.setString(6, encode(password));
            q.executeUpdate();
        }
        text(ex, 201, "Account created. You can sign in now.");
    }

    static String encode(String password) throws GeneralSecurityException {
        byte[] salt = new byte[16];
        RANDOM.nextBytes(salt);
        return HEX.formatHex(salt) + ":" + HEX.formatHex(hash(password, salt));
    }

    // Returns the user's id, or 0 if the username or password is wrong.
    static int check(Connection db, String username, String password) throws Exception {
        try (PreparedStatement q = db.prepareStatement(
                "SELECT id, password_hash FROM users WHERE email = ? OR phone = ?")) {
            q.setString(1, username.trim().toLowerCase());
            q.setString(2, username.trim());
            ResultSet r = q.executeQuery();
            return r.next() && matches(password, r.getString("password_hash")) ? r.getInt("id") : 0;
        }
    }

    static void signIn(HttpExchange ex) throws Exception {
        Map<String, String> f = form(ex);
        try (Connection db = db()) {
            int id = check(db, f.getOrDefault("username", ""), f.getOrDefault("password", ""));
            if (id == 0) {
                text(ex, 401, "Username or password is incorrect.");
                return;
            }
            byte[] bytes = new byte[32];
            RANDOM.nextBytes(bytes);
            String token = HEX.formatHex(bytes);
            try (PreparedStatement s = db.prepareStatement(
                    "INSERT INTO sessions VALUES (?, ?, NOW() + INTERVAL 1 DAY)")) {
                s.setString(1, token);
                s.setInt(2, id);
                s.executeUpdate();
            }
            setCookie(ex, token, 86400);
            text(ex, 200, "Signed in");
        }
    }

    static void changePassword(HttpExchange ex) throws Exception {
        Map<String, String> f = form(ex);
        String next = f.getOrDefault("newPassword", "");
        if (next.length() < 8 || !next.equals(f.get("confirm"))) {
            text(ex, 400, "New passwords must match and have 8 or more characters.");
            return;
        }
        try (Connection db = db()) {
            int id = check(db, f.getOrDefault("username", ""), f.getOrDefault("password", ""));
            if (id == 0) {
                text(ex, 401, "Username or current password is incorrect.");
                return;
            }
            try (PreparedStatement u = db.prepareStatement("UPDATE users SET password_hash = ? WHERE id = ?");
                    PreparedStatement d = db.prepareStatement("DELETE FROM sessions WHERE user_id = ?")) {
                u.setString(1, encode(next));
                u.setInt(2, id);
                u.executeUpdate();
                d.setInt(1, id);
                d.executeUpdate();
            }
        }
        text(ex, 200, "Password changed. Sign in with the new one.");
    }

    static void signOut(HttpExchange ex) throws Exception {
        try (Connection db = db();
                PreparedStatement q = db.prepareStatement("DELETE FROM sessions WHERE token = ?")) {
            q.setString(1, token(ex));
            q.executeUpdate();
        }
        setCookie(ex, "", 0);
        text(ex, 200, "Signed out");
    }

    static void me(HttpExchange ex) throws Exception {
        try (Connection db = db();
                PreparedStatement q = db.prepareStatement(
                        "SELECT u.name FROM sessions s JOIN users u ON u.id = s.user_id "
                                + "WHERE s.token = ? AND s.expires_at > NOW()")) {
            q.setString(1, token(ex));
            ResultSet r = q.executeQuery();
            if (r.next())
                text(ex, 200, r.getString("name"));
            else
                text(ex, 401, "Not signed in");
        }
    }

    static void page(HttpExchange ex, String path) throws IOException {
        String file = switch (path) {
            case "/", "/index.html" -> "index.html";
            case "/home.html" -> "home.html";
            case "/style.css" -> "style.css";
            default -> null;
        };
        if (file == null) {
            text(ex, 404, "Not found");
            return;
        }
        String type = file.endsWith(".css") ? "text/css" : "text/html";
        send(ex, 200, type, Files.readAllBytes(Path.of("public", file)));
    }

    static Connection db() throws SQLException {
        return DriverManager.getConnection(DB_URL, DB_USER, DB_PASSWORD);
    }

    static byte[] hash(String password, byte[] salt) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, 600_000, 256);
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
    }

    static boolean matches(String password, String stored) throws GeneralSecurityException {
        String[] p = stored.split(":");
        return MessageDigest.isEqual(hash(password, HEX.parseHex(p[0])), HEX.parseHex(p[1]));
    }

    static Map<String, String> form(HttpExchange ex) throws IOException {
        String body = new String(ex.getRequestBody().readNBytes(4096), StandardCharsets.UTF_8);
        Map<String, String> map = new HashMap<>();
        for (String pair : body.split("&")) {
            String[] kv = pair.split("=", 2);
            if (kv.length == 2)
                map.put(kv[0], URLDecoder.decode(kv[1], StandardCharsets.UTF_8));
        }
        return map;
    }

    static String token(HttpExchange ex) {
        String header = ex.getRequestHeaders().getFirst("Cookie");
        if (header != null)
            for (String c : header.split(";"))
                if (c.trim().startsWith("session="))
                    return c.trim().substring(8);
        return "";
    }

    static void setCookie(HttpExchange ex, String value, int maxAge) {
        ex.getResponseHeaders().add("Set-Cookie",
                "session=" + value + "; Path=/; HttpOnly; SameSite=Strict; Max-Age=" + maxAge);
    }

    static void text(HttpExchange ex, int status, String message) throws IOException {
        send(ex, status, "text/plain", message.getBytes(StandardCharsets.UTF_8));
    }

    static void send(HttpExchange ex, int status, String type, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", type + "; charset=utf-8");
        ex.sendResponseHeaders(status, body.length);
        ex.getResponseBody().write(body);
    }

    static String env(String key, String fallback) {
        return System.getenv().getOrDefault(key, fallback);
    }
}
