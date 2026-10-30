-- Safe migration for old thermal_db to next-semester schema.
-- Run only if you already created the old database and do not want to recreate it.
USE thermal_db;

DROP PROCEDURE IF EXISTS add_column_if_missing;
DELIMITER $$
CREATE PROCEDURE add_column_if_missing(IN tbl VARCHAR(64), IN col VARCHAR(64), IN ddl TEXT)
BEGIN
    IF NOT EXISTS (
        SELECT 1 FROM INFORMATION_SCHEMA.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = tbl AND COLUMN_NAME = col
    ) THEN
        SET @s = ddl;
        PREPARE stmt FROM @s;
        EXECUTE stmt;
        DEALLOCATE PREPARE stmt;
    END IF;
END$$
DELIMITER ;

CALL add_column_if_missing('detections','location_summary',     'ALTER TABLE detections ADD COLUMN location_summary TEXT');
CALL add_column_if_missing('detections','recommendation',        'ALTER TABLE detections ADD COLUMN recommendation TEXT');
CALL add_column_if_missing('detections','maintenance_priority',  'ALTER TABLE detections ADD COLUMN maintenance_priority VARCHAR(30) DEFAULT ''LOW''');
CALL add_column_if_missing('detections','risk_score',            'ALTER TABLE detections ADD COLUMN risk_score DOUBLE DEFAULT 0.0');
CALL add_column_if_missing('detections','prediction_source',     'ALTER TABLE detections ADD COLUMN prediction_source VARCHAR(50) DEFAULT ''unknown''');
CALL add_column_if_missing('detections','repair_status',         'ALTER TABLE detections ADD COLUMN repair_status VARCHAR(30) DEFAULT ''PENDING''');
CALL add_column_if_missing('detections','annotated_image_path',  'ALTER TABLE detections ADD COLUMN annotated_image_path TEXT');
CALL add_column_if_missing('detections','heatmap_image_path',    'ALTER TABLE detections ADD COLUMN heatmap_image_path TEXT');

CREATE TABLE IF NOT EXISTS alerts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    detection_id INT NULL,
    panel_id VARCHAR(50) NOT NULL,
    severity VARCHAR(20) NOT NULL,
    message TEXT NOT NULL,
    resolved BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS maintenance_logs (
    id INT AUTO_INCREMENT PRIMARY KEY,
    detection_id INT NULL,
    panel_id VARCHAR(50) NOT NULL,
    priority VARCHAR(30) DEFAULT 'LOW',
    repair_status VARCHAR(30) DEFAULT 'PENDING',
    action_taken TEXT NOT NULL,
    technician VARCHAR(100) DEFAULT 'Unassigned',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NULL
);

CREATE TABLE IF NOT EXISTS model_predictions (
    id INT AUTO_INCREMENT PRIMARY KEY,
    detection_id INT NULL,
    model_name VARCHAR(100) NOT NULL,
    confidence DOUBLE DEFAULT 0.0,
    model_source VARCHAR(50),
    raw_output JSON NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS reports (
    id INT AUTO_INCREMENT PRIMARY KEY,
    report_path TEXT NOT NULL,
    report_type VARCHAR(20) DEFAULT 'PDF',
    generated_by INT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

DROP PROCEDURE IF EXISTS add_column_if_missing;
SELECT 'Next-semester migration complete!' AS status;
