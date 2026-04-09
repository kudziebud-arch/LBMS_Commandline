package com.library.config;

import org.h2.jdbcx.JdbcConnectionPool;

import javax.sql.DataSource;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Simple database configuration helper for an embedded H2 database.
 * <p>
 * This is used for local persistence of library data.
 */
public final class Database {
    private static final String JDBC_URL = "jdbc:h2:./data/library;AUTO_SERVER=TRUE";
    private static final String JDBC_USER = "sa";
    private static final String JDBC_PASSWORD = "";

    private static final JdbcConnectionPool CONNECTION_POOL =
            JdbcConnectionPool.create(JDBC_URL, JDBC_USER, JDBC_PASSWORD);

    static {
        initializeSchema();
    }

    private Database() {
        // utility
    }

    public static DataSource getDataSource() {
        return CONNECTION_POOL;
    }

    private static void initializeSchema() {
        try (Connection conn = CONNECTION_POOL.getConnection();
             Statement stmt = conn.createStatement()) {
            String schema = loadResourceAsString("/schema.sql");
            for (String statement : schema.split(";\s*\n")) {
                String trimmed = statement.trim();
                if (!trimmed.isEmpty()) {
                    stmt.execute(trimmed);
                }
            }
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to initialize database schema", ex);
        }
    }

    private static String loadResourceAsString(String resourcePath) {
        // First, try classpath resource
        try (InputStream in = Database.class.getResourceAsStream(resourcePath)) {
            if (in != null) {
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                    StringBuilder sb = new StringBuilder();
                    String line;
                    while ((line = reader.readLine()) != null) {
                        sb.append(line).append("\n");
                    }
                    return sb.toString();
                }
            }
        } catch (Exception ignored) {
            // fallback to file path below
        }

        // Fallback: try absolute or relative file path
        java.nio.file.Path[] candidates = new java.nio.file.Path[] {
                java.nio.file.Paths.get("src/main/resources", resourcePath.replaceFirst("^/", "")),
                java.nio.file.Paths.get("schema.sql"),
                java.nio.file.Paths.get("src/main/resources/schema.sql")
        };

        for (java.nio.file.Path path : candidates) {
            if (java.nio.file.Files.exists(path)) {
                try {
                    return java.nio.file.Files.readString(path, StandardCharsets.UTF_8);
                } catch (Exception e) {
                    throw new IllegalStateException("Failed to read schema file from " + path, e);
                }
            }
        }

        throw new IllegalStateException("Database schema resource not found: " + resourcePath);
    }
}
