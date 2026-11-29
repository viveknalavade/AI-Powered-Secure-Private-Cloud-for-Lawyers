-- Run as a MySQL database administrator. Flyway creates tables on application startup.
CREATE DATABASE IF NOT EXISTS secure_lawyer_cloud
    CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;

-- Create a dedicated account separately with your own password:
-- CREATE USER 'secure_lawyer_app'@'localhost' IDENTIFIED BY '<your local password>';
-- GRANT SELECT, INSERT, UPDATE, DELETE ON secure_lawyer_cloud.* TO 'secure_lawyer_app'@'localhost';
-- For local development with automatic Flyway migrations, the startup account also needs:
-- GRANT CREATE, ALTER, INDEX, REFERENCES ON secure_lawyer_cloud.* TO 'secure_lawyer_app'@'localhost';
-- Production should use a separate migration account; do not grant global privileges.
