-- ============================================================
-- AI-Based Thermal Electrical Panel Fault Detection and
-- Predictive Maintenance System - Next Semester Upgrade Schema
-- Run:
--     mysql -u root -p < thermal_detection.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS thermal_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE thermal_db;

CREATE TABLE IF NOT EXISTS users (
    id            INT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL UNIQUE,
    password_hash VARCHAR(128) NOT NULL,
    salt          VARCHAR(64)  NOT NULL,
    role          ENUM('admin','technician','viewer','user') NOT NULL DEFAULT 'viewer',
    created_at    TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    last_login    TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS panels (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    panel_id    VARCHAR(50) NOT NULL UNIQUE,
    location    VARCHAR(255),
    description TEXT,
    created_at  TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS detections (
    id                    INT AUTO_INCREMENT PRIMARY KEY,
    panel_id              VARCHAR(50)  NOT NULL,
    filename              VARCHAR(255) NOT NULL,
    status                VARCHAR(20)  NOT NULL,
    severity              VARCHAR(20)  NOT NULL,
    fault_count           INT          NOT NULL DEFAULT 0,
    primary_fault         VARCHAR(100) NOT NULL DEFAULT 'None',
    detected_classes      TEXT,
    location_summary      TEXT,
    max_temperature       DOUBLE       NOT NULL DEFAULT 0.0,
    avg_temperature       DOUBLE       NOT NULL DEFAULT 0.0,
    anomaly_score         DOUBLE       NOT NULL DEFAULT 0.0,
    risk_score            DOUBLE       NOT NULL DEFAULT 0.0,
    prediction_source     VARCHAR(50)  DEFAULT 'unknown',
    maintenance_priority  VARCHAR(30)  DEFAULT 'LOW',
    recommendation        TEXT,
    repair_status         VARCHAR(30)  DEFAULT 'PENDING',
    annotated_image_path  TEXT,
    heatmap_image_path    TEXT,
    detection_time        TIMESTAMP    DEFAULT CURRENT_TIMESTAMP,
    user_id               INT          NOT NULL,
    FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS alerts (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    detection_id INT NULL,
    panel_id     VARCHAR(50) NOT NULL,
    severity     VARCHAR(20) NOT NULL,
    message      TEXT NOT NULL,
    resolved     BOOLEAN NOT NULL DEFAULT FALSE,
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS maintenance_logs (
    id             INT AUTO_INCREMENT PRIMARY KEY,
    detection_id   INT NULL,
    panel_id       VARCHAR(50) NOT NULL,
    priority       VARCHAR(30) DEFAULT 'LOW',
    repair_status  VARCHAR(30) DEFAULT 'PENDING',
    action_taken   TEXT NOT NULL,
    technician     VARCHAR(100) DEFAULT 'Unassigned',
    created_at     TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at     TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS model_predictions (
    id               INT AUTO_INCREMENT PRIMARY KEY,
    detection_id      INT NULL,
    model_name        VARCHAR(100) NOT NULL,
    confidence        DOUBLE DEFAULT 0.0,
    model_source      VARCHAR(50),
    raw_output        JSON NULL,
    created_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS reports (
    id           INT AUTO_INCREMENT PRIMARY KEY,
    report_path  TEXT NOT NULL,
    report_type  VARCHAR(20) DEFAULT 'PDF',
    generated_by INT NULL,
    created_at   TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS audit_logs (
    id         INT AUTO_INCREMENT PRIMARY KEY,
    user_id    INT NULL,
    action     VARCHAR(100) NOT NULL,
    details    TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Demo admin account. Change this password before final demo/deployment.
INSERT IGNORE INTO users (username, password_hash, salt, role)
VALUES ('admin', SHA2(CONCAT('SALT_ADMIN', 'admin123'), 256), 'SALT_ADMIN', 'admin');

DROP PROCEDURE IF EXISTS create_index_if_missing;
DELIMITER $$
CREATE PROCEDURE create_index_if_missing(IN tbl VARCHAR(64), IN idx VARCHAR(64), IN ddl TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND INDEX_NAME = idx
    ) THEN
        SET @s = ddl;
        PREPARE stmt FROM @s;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL create_index_if_missing('detections','idx_detections_panel',    'CREATE INDEX idx_detections_panel ON detections(panel_id)');
CALL create_index_if_missing('detections','idx_detections_severity', 'CREATE INDEX idx_detections_severity ON detections(severity)');
CALL create_index_if_missing('detections','idx_detections_user',     'CREATE INDEX idx_detections_user ON detections(user_id)');
CALL create_index_if_missing('detections','idx_detections_time',     'CREATE INDEX idx_detections_time ON detections(detection_time)');
CALL create_index_if_missing('alerts','idx_alerts_panel',            'CREATE INDEX idx_alerts_panel ON alerts(panel_id)');
CALL create_index_if_missing('maintenance_logs','idx_maint_panel',   'CREATE INDEX idx_maint_panel ON maintenance_logs(panel_id)');

DROP PROCEDURE IF EXISTS create_index_if_missing;

SELECT 'Next semester database setup complete!' AS status;
