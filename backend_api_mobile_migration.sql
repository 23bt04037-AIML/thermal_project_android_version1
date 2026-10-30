-- Mobile API additions / checks for the thermal_db schema.
-- Run this only if your old database does not have next-semester tables.

USE thermal_db;

CREATE TABLE IF NOT EXISTS api_tokens_audit (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL,
    device_name VARCHAR(100),
    action VARCHAR(100) NOT NULL,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

ALTER TABLE detections
    ADD COLUMN IF NOT EXISTS mobile_source VARCHAR(50) DEFAULT 'desktop_or_api';

ALTER TABLE maintenance_logs
    ADD COLUMN IF NOT EXISTS mobile_updated BOOLEAN NOT NULL DEFAULT FALSE;

SELECT 'Mobile migration complete' AS status;
