package com.meerae.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * JDBC connection factory for MySQL.
 * Configure via environment variables MEERAE_DB_URL, MEERAE_DB_USER, MEERAE_DB_PASSWORD
 * or use the local development defaults below.
 */
public final class DBConnection {
    private static final String DEFAULT_URL =
        "jdbc:mysql://localhost:3306/meerae_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASSWORD = "prathamesh1234";

    static {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new ExceptionInInitializerError("MySQL JDBC Driver not found in WEB-INF/lib: " + e.getMessage());
        }
    }

    private DBConnection() {}

    public static Connection getConnection() throws SQLException {
        String url = env("MEERAE_DB_URL", DEFAULT_URL);
        String user = env("MEERAE_DB_USER", DEFAULT_USER);
        String password = env("MEERAE_DB_PASSWORD", DEFAULT_PASSWORD);
        return DriverManager.getConnection(url, user, password);
    }

    private static String env(String key, String fallback) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val : fallback;
    }
}
