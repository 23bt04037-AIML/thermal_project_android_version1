package com.example.thermal;

import java.sql.*;
import java.util.logging.Logger;

/**
 * Manages the MySQL connection and verifies all next-semester tables/columns.
 */
public class DatabaseManager {

    private static final Logger LOG = Logger.getLogger(DatabaseManager.class.getName());

    private static final String DEFAULT_URL  = "jdbc:mysql://localhost:3306/thermal_db"
            + "?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DEFAULT_USER = "root";
    private static final String DEFAULT_PASS = "";

    private static Connection connection = null;
    private static boolean dbAvailable   = false;

    static { initConnection(); }

    private static void initConnection() {
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
            String url  = System.getProperty("db.url",      DEFAULT_URL);
            String user = System.getProperty("db.user",     DEFAULT_USER);
            String pass = System.getProperty("db.password", DEFAULT_PASS);
            connection   = DriverManager.getConnection(url, user, pass);
            dbAvailable  = true;
            LOG.info("✅ MySQL connected: " + url);
            ensureTablesExist();
        } catch (Exception e) {
            dbAvailable = false;
            LOG.warning("⚠️ MySQL not available – running in offline mode. " + e.getMessage());
        }
    }

    public static Connection getConnection() {
        if (!dbAvailable) return null;
        try {
            if (connection == null || connection.isClosed()) initConnection();
        } catch (SQLException e) {
            LOG.warning("Connection check failed: " + e.getMessage());
        }
        return connection;
    }

    public static boolean isAvailable() { return dbAvailable; }

    private static void ensureTablesExist() {
        try (Statement st = connection.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "username VARCHAR(50) NOT NULL UNIQUE," +
                    "password_hash VARCHAR(128) NOT NULL," +
                    "salt VARCHAR(64) NOT NULL," +
                    "role VARCHAR(20) NOT NULL DEFAULT 'viewer'," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "last_login TIMESTAMP NULL)");

            st.execute("CREATE TABLE IF NOT EXISTS detections (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "panel_id VARCHAR(50) NOT NULL," +
                    "filename VARCHAR(255) NOT NULL," +
                    "status VARCHAR(20) NOT NULL," +
                    "severity VARCHAR(20) NOT NULL," +
                    "fault_count INT NOT NULL DEFAULT 0," +
                    "primary_fault VARCHAR(100) NOT NULL DEFAULT 'None'," +
                    "detected_classes TEXT," +
                    "max_temperature DOUBLE NOT NULL DEFAULT 0.0," +
                    "avg_temperature DOUBLE NOT NULL DEFAULT 0.0," +
                    "anomaly_score DOUBLE NOT NULL DEFAULT 0.0," +
                    "detection_time TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "user_id INT NOT NULL)");

            // Safe migration columns for upgraded schema.
            addColumnIfMissing("detections", "location_summary", "ALTER TABLE detections ADD COLUMN location_summary TEXT");
            addColumnIfMissing("detections", "recommendation", "ALTER TABLE detections ADD COLUMN recommendation TEXT");
            addColumnIfMissing("detections", "maintenance_priority", "ALTER TABLE detections ADD COLUMN maintenance_priority VARCHAR(30) DEFAULT 'LOW'");
            addColumnIfMissing("detections", "risk_score", "ALTER TABLE detections ADD COLUMN risk_score DOUBLE DEFAULT 0.0");
            addColumnIfMissing("detections", "prediction_source", "ALTER TABLE detections ADD COLUMN prediction_source VARCHAR(50) DEFAULT 'unknown'");
            addColumnIfMissing("detections", "repair_status", "ALTER TABLE detections ADD COLUMN repair_status VARCHAR(30) DEFAULT 'PENDING'");
            addColumnIfMissing("detections", "annotated_image_path", "ALTER TABLE detections ADD COLUMN annotated_image_path TEXT");
            addColumnIfMissing("detections", "heatmap_image_path", "ALTER TABLE detections ADD COLUMN heatmap_image_path TEXT");

            st.execute("CREATE TABLE IF NOT EXISTS panels (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "panel_id VARCHAR(50) NOT NULL UNIQUE," +
                    "location VARCHAR(255)," +
                    "description TEXT," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            st.execute("CREATE TABLE IF NOT EXISTS alerts (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "detection_id INT NULL," +
                    "panel_id VARCHAR(50) NOT NULL," +
                    "severity VARCHAR(20) NOT NULL," +
                    "message TEXT NOT NULL," +
                    "resolved BOOLEAN NOT NULL DEFAULT FALSE," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            st.execute("CREATE TABLE IF NOT EXISTS maintenance_logs (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "detection_id INT NULL," +
                    "panel_id VARCHAR(50) NOT NULL," +
                    "priority VARCHAR(30) DEFAULT 'LOW'," +
                    "repair_status VARCHAR(30) DEFAULT 'PENDING'," +
                    "action_taken TEXT NOT NULL," +
                    "technician VARCHAR(100)," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                    "updated_at TIMESTAMP NULL)");
            addColumnIfMissing("maintenance_logs", "detection_id", "ALTER TABLE maintenance_logs ADD COLUMN detection_id INT NULL");
            addColumnIfMissing("maintenance_logs", "priority", "ALTER TABLE maintenance_logs ADD COLUMN priority VARCHAR(30) DEFAULT 'LOW'");
            addColumnIfMissing("maintenance_logs", "repair_status", "ALTER TABLE maintenance_logs ADD COLUMN repair_status VARCHAR(30) DEFAULT 'PENDING'");
            addColumnIfMissing("maintenance_logs", "updated_at", "ALTER TABLE maintenance_logs ADD COLUMN updated_at TIMESTAMP NULL");

            st.execute("CREATE TABLE IF NOT EXISTS audit_logs (" +
                    "id INT AUTO_INCREMENT PRIMARY KEY," +
                    "user_id INT NULL," +
                    "action VARCHAR(100) NOT NULL," +
                    "details TEXT," +
                    "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            try (PreparedStatement ps = connection.prepareStatement(
                    "INSERT IGNORE INTO users (username, password_hash, salt, role) VALUES (?,?,?,?)")) {
                String salt = "SALT_ADMIN";
                ps.setString(1, "admin");
                ps.setString(2, hashPassword(salt, "admin123"));
                ps.setString(3, salt);
                ps.setString(4, "admin");
                ps.executeUpdate();
            }
            LOG.info("Tables verified/created for next-semester version.");
        } catch (Exception e) {
            LOG.warning("Table creation/migration failed: " + e.getMessage());
        }
    }

    private static void addColumnIfMissing(String table, String column, String ddl) {
        try {
            DatabaseMetaData meta = connection.getMetaData();
            try (ResultSet rs = meta.getColumns(connection.getCatalog(), null, table, column)) {
                if (rs.next()) return;
            }
            try (Statement st = connection.createStatement()) { st.execute(ddl); }
        } catch (Exception e) {
            // Usually safe to ignore if another MySQL variant reports metadata differently.
            LOG.fine("addColumnIfMissing skipped for " + table + "." + column + ": " + e.getMessage());
        }
    }

    public static String hashPassword(String salt, String password) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] bytes = md.digest((salt + password).getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : bytes) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { throw new RuntimeException("Hashing failed", e); }
    }

    public static String generateSalt() {
        java.util.Random rnd = new java.util.Random();
        String chars = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        StringBuilder sb = new StringBuilder(16);
        for (int i = 0; i < 16; i++) sb.append(chars.charAt(rnd.nextInt(chars.length())));
        return sb.toString();
    }

    public static void closeConnection() {
        try { if (connection != null && !connection.isClosed()) connection.close(); }
        catch (SQLException e) { LOG.warning("Close error: " + e.getMessage()); }
    }
}
