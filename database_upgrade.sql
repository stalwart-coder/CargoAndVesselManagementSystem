-- Upgrade script: extends existing cargo_vessel_management database for enhanced features.
-- Run AFTER the original database.sql.

USE cargo_vessel_management;

-- 1. users: add CUSTOMER role + last_login
ALTER TABLE users MODIFY role ENUM('ADMIN', 'OPERATOR', 'CUSTOMER') NOT NULL;
ALTER TABLE users ADD COLUMN last_login TIMESTAMP NULL AFTER updated_at;

-- 2. customers: link to users + add city/country
ALTER TABLE customers ADD COLUMN user_id BIGINT NULL AFTER id;
ALTER TABLE customers ADD COLUMN city VARCHAR(80) NULL AFTER address;
ALTER TABLE customers ADD COLUMN country VARCHAR(80) NULL AFTER city;
ALTER TABLE customers ADD CONSTRAINT uq_customers_user_id UNIQUE (user_id);
ALTER TABLE customers ADD CONSTRAINT fk_customers_user FOREIGN KEY (user_id)
    REFERENCES users(id) ON UPDATE CASCADE ON DELETE SET NULL;

-- 3. cargo: add PENDING, ASSIGNED statuses
ALTER TABLE cargo MODIFY cargo_status ENUM('REGISTERED','PENDING','ASSIGNED','LOADED','IN_TRANSIT','DELIVERED','CANCELLED')
    NOT NULL DEFAULT 'REGISTERED';

-- 4. shipments: map old BOOKED -> PENDING before changing enum
UPDATE shipments SET shipment_status = 'PENDING' WHERE shipment_status = 'BOOKED';
ALTER TABLE shipments MODIFY shipment_status ENUM(
    'PENDING','APPROVED','CARGO_RECEIVED','LOADED','IN_TRANSIT','ARRIVED_AT_PORT',
    'OUT_FOR_DELIVERY','DELIVERED','CANCELLED','REJECTED'
) NOT NULL DEFAULT 'PENDING';

-- 5. shipment_status_history: create if missing, then map old BOOKED -> PENDING before changing enum
CREATE TABLE IF NOT EXISTS shipment_status_history (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    shipment_id BIGINT NOT NULL,
    status ENUM(
        'BOOKED',
        'CARGO_RECEIVED',
        'LOADED',
        'IN_TRANSIT',
        'ARRIVED_AT_PORT',
        'OUT_FOR_DELIVERY',
        'DELIVERED',
        'CANCELLED'
    ) NOT NULL,
    remarks VARCHAR(500),
    changed_by BIGINT,
    changed_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_history_shipment FOREIGN KEY (shipment_id) REFERENCES shipments(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE SET NULL,
    INDEX idx_history_shipment (shipment_id),
    INDEX idx_history_status (status),
    INDEX idx_history_changed_at (changed_at)
);

UPDATE shipment_status_history SET status = 'PENDING' WHERE status = 'BOOKED';
ALTER TABLE shipment_status_history MODIFY status ENUM(
    'PENDING','APPROVED','CARGO_RECEIVED','LOADED','IN_TRANSIT','ARRIVED_AT_PORT',
    'OUT_FOR_DELIVERY','DELIVERED','CANCELLED','REJECTED'
) NOT NULL;

-- 6. notifications table (in-app notifications)
CREATE TABLE IF NOT EXISTS notifications (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    title VARCHAR(200) NOT NULL,
    message VARCHAR(1000) NOT NULL,
    is_read BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_notifications_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    INDEX idx_notifications_user (user_id),
    INDEX idx_notifications_read (is_read)
);

-- 7. password reset tokens
CREATE TABLE IF NOT EXISTS password_reset_tokens (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    token VARCHAR(64) NOT NULL,
    expires_at TIMESTAMP NOT NULL,
    used BOOLEAN NOT NULL DEFAULT FALSE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uq_password_reset_token UNIQUE (token),
    CONSTRAINT fk_password_reset_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE CASCADE,
    INDEX idx_password_reset_user (user_id),
    INDEX idx_password_reset_expires (expires_at)
);

-- 8. email notification settings
CREATE TABLE IF NOT EXISTS email_settings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    smtp_host VARCHAR(200) NOT NULL,
    smtp_port INT NOT NULL,
    username VARCHAR(200),
    password VARCHAR(500),
    from_address VARCHAR(200) NOT NULL,
    from_name VARCHAR(200) NOT NULL DEFAULT 'Cargo Management System',
    use_tls BOOLEAN NOT NULL DEFAULT TRUE,
    shipment_status_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 9. audit log for refined role-based access tracking
CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    action VARCHAR(100) NOT NULL,
    entity_type VARCHAR(50),
    entity_id BIGINT,
    details VARCHAR(1000),
    ip_address VARCHAR(45),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_logs_user FOREIGN KEY (user_id) REFERENCES users(id)
        ON UPDATE CASCADE ON DELETE SET NULL,
    INDEX idx_audit_logs_user (user_id),
    INDEX idx_audit_logs_action (action),
    INDEX idx_audit_logs_created (created_at)
);

-- 10. Insert default email settings
INSERT INTO email_settings (smtp_host, smtp_port, username, password, from_address, from_name, use_tls)
VALUES ('smtp.gmail.com', 587, NULL, NULL, 'noreply@cargo-management.com', 'Cargo Management System', TRUE)
ON DUPLICATE KEY UPDATE id = id;

-- 11. Link existing sample customers to compatible users (best effort; skips if already linked)
UPDATE customers SET city = 'Mumbai', country = 'India' WHERE city IS NULL AND customer_name = 'Aarav Mehta';
UPDATE customers SET city = 'Kochi', country = 'India' WHERE city IS NULL AND customer_name = 'Priya Nair';
UPDATE customers SET city = 'New Delhi', country = 'India' WHERE city IS NULL AND customer_name = 'Rohan Kapoor';