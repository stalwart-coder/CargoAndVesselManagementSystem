CREATE DATABASE IF NOT EXISTS cargo_vessel_management
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE cargo_vessel_management;

DROP TABLE IF EXISTS shipment_status_history;
DROP TABLE IF EXISTS shipments;
DROP TABLE IF EXISTS cargo;
DROP TABLE IF EXISTS vessels;
DROP TABLE IF EXISTS ports;
DROP TABLE IF EXISTS customers;
DROP TABLE IF EXISTS users;

CREATE TABLE users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(50) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role ENUM('ADMIN', 'OPERATOR', 'CUSTOMER') NOT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_users_username UNIQUE (username)
);

CREATE TABLE customers (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_name VARCHAR(120) NOT NULL,
    company_name VARCHAR(120),
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(150) NOT NULL,
    address VARCHAR(500) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_customers_email UNIQUE (email),
    CONSTRAINT uq_customers_phone UNIQUE (phone),
    CONSTRAINT chk_customers_email CHECK (email LIKE '%_@_%._%'),
    CONSTRAINT chk_customers_phone CHECK (CHAR_LENGTH(phone) >= 7)
);

CREATE TABLE ports (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    port_name VARCHAR(120) NOT NULL,
    country VARCHAR(80) NOT NULL,
    city VARCHAR(80) NOT NULL,
    un_locode VARCHAR(10) NOT NULL,
    contact_number VARCHAR(20),
    status ENUM('ACTIVE', 'INACTIVE') NOT NULL DEFAULT 'ACTIVE',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_ports_un_locode UNIQUE (un_locode),
    INDEX idx_ports_name (port_name),
    INDEX idx_ports_status (status)
);

CREATE TABLE vessels (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    vessel_name VARCHAR(120) NOT NULL,
    imo_number VARCHAR(20) NOT NULL,
    vessel_type ENUM('CONTAINER_SHIP', 'CARGO_SHIP', 'BULK_CARRIER', 'TANKER', 'RO_RO_SHIP') NOT NULL,
    capacity DECIMAL(12,2) NOT NULL,
    current_port_id BIGINT,
    status ENUM('AVAILABLE', 'IN_TRANSIT', 'MAINTENANCE', 'DOCKED') NOT NULL DEFAULT 'AVAILABLE',
    owner_company VARCHAR(150) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_vessels_imo_number UNIQUE (imo_number),
    CONSTRAINT chk_vessels_capacity CHECK (capacity > 0),
    CONSTRAINT fk_vessels_current_port FOREIGN KEY (current_port_id) REFERENCES ports(id)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    INDEX idx_vessels_name (vessel_name),
    INDEX idx_vessels_type (vessel_type),
    INDEX idx_vessels_status (status)
);

CREATE TABLE cargo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    cargo_name VARCHAR(120) NOT NULL,
    cargo_type ENUM('GENERAL', 'CONTAINER', 'BULK', 'LIQUID', 'PERISHABLE', 'HAZARDOUS') NOT NULL,
    description VARCHAR(500),
    weight DECIMAL(12,2) NOT NULL,
    quantity INT NOT NULL,
    source_port_id BIGINT NOT NULL,
    destination_port_id BIGINT NOT NULL,
    customer_id BIGINT NOT NULL,
    shipment_id BIGINT NULL,
    cargo_status ENUM('REGISTERED', 'LOADED', 'IN_TRANSIT', 'DELIVERED', 'CANCELLED') NOT NULL DEFAULT 'REGISTERED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT chk_cargo_weight CHECK (weight > 0),
    CONSTRAINT chk_cargo_quantity CHECK (quantity > 0),
    CONSTRAINT fk_cargo_source_port FOREIGN KEY (source_port_id) REFERENCES ports(id)
        ON UPDATE CASCADE,
    CONSTRAINT fk_cargo_destination_port FOREIGN KEY (destination_port_id) REFERENCES ports(id)
        ON UPDATE CASCADE,
    CONSTRAINT fk_cargo_customer FOREIGN KEY (customer_id) REFERENCES customers(id)
        ON UPDATE CASCADE,
    INDEX idx_cargo_name (cargo_name),
    INDEX idx_cargo_type (cargo_type),
    INDEX idx_cargo_status (cargo_status),
    INDEX idx_cargo_customer (customer_id)
);

CREATE TABLE shipments (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    tracking_number VARCHAR(30) NOT NULL,
    customer_id BIGINT NOT NULL,
    cargo_id BIGINT NOT NULL,
    vessel_id BIGINT NULL,
    source_port_id BIGINT NOT NULL,
    destination_port_id BIGINT NOT NULL,
    shipment_date DATE NOT NULL,
    expected_delivery_date DATE NOT NULL,
    actual_delivery_date DATE NULL,
    shipment_status ENUM(
        'BOOKED',
        'CARGO_RECEIVED',
        'LOADED',
        'IN_TRANSIT',
        'ARRIVED_AT_PORT',
        'OUT_FOR_DELIVERY',
        'DELIVERED',
        'CANCELLED'
    ) NOT NULL DEFAULT 'BOOKED',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_shipments_tracking_number UNIQUE (tracking_number),
    CONSTRAINT uq_shipments_cargo UNIQUE (cargo_id),
    CONSTRAINT chk_shipments_expected_date CHECK (expected_delivery_date >= shipment_date),
    CONSTRAINT fk_shipments_customer FOREIGN KEY (customer_id) REFERENCES customers(id)
        ON UPDATE CASCADE,
    CONSTRAINT fk_shipments_cargo FOREIGN KEY (cargo_id) REFERENCES cargo(id)
        ON UPDATE CASCADE,
    CONSTRAINT fk_shipments_vessel FOREIGN KEY (vessel_id) REFERENCES vessels(id)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    CONSTRAINT fk_shipments_source_port FOREIGN KEY (source_port_id) REFERENCES ports(id)
        ON UPDATE CASCADE,
    CONSTRAINT fk_shipments_destination_port FOREIGN KEY (destination_port_id) REFERENCES ports(id)
        ON UPDATE CASCADE,
    INDEX idx_shipments_customer (customer_id),
    INDEX idx_shipments_vessel (vessel_id),
    INDEX idx_shipments_status (shipment_status),
    INDEX idx_shipments_source_port (source_port_id),
    INDEX idx_shipments_destination_port (destination_port_id)
);

ALTER TABLE cargo
    ADD CONSTRAINT fk_cargo_shipment FOREIGN KEY (shipment_id) REFERENCES shipments(id)
        ON UPDATE CASCADE
        ON DELETE SET NULL;

CREATE TABLE shipment_status_history (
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
        ON UPDATE CASCADE
        ON DELETE CASCADE,
    CONSTRAINT fk_history_user FOREIGN KEY (changed_by) REFERENCES users(id)
        ON UPDATE CASCADE
        ON DELETE SET NULL,
    INDEX idx_history_shipment (shipment_id),
    INDEX idx_history_status (status),
    INDEX idx_history_changed_at (changed_at)
);

-- Default credentials: admin / admin123, operator / operator123
INSERT INTO users (username, password_hash, role) VALUES
('admin', '240be518fabd2724ddb6f04eeb1da5967448d7e831c08c8fa822809f74c720a9', 'ADMIN'),
('operator', 'ec6e1c25258002eb1c67d15c7f45da7945fa4c58778fd7d88faa5e53e3b4698d', 'OPERATOR');

INSERT INTO customers (customer_name, company_name, phone, email, address) VALUES
('Aarav Mehta', 'Mehta Trading Co.', '+919810001111', 'aarav.mehta@example.com', 'Nariman Point, Mumbai, Maharashtra'),
('Priya Nair', 'Coastal Foods Pvt Ltd', '+919810002222', 'priya.nair@example.com', 'Fort Kochi, Kerala'),
('Rohan Kapoor', 'Kapoor Industrial Supplies', '+919810003333', 'rohan.kapoor@example.com', 'Connaught Place, New Delhi');

INSERT INTO ports (port_name, country, city, un_locode, contact_number, status) VALUES
('Jawaharlal Nehru Port', 'India', 'Navi Mumbai', 'INNSA', '+912227248000', 'ACTIVE'),
('Chennai Port', 'India', 'Chennai', 'INMAA', '+914425312000', 'ACTIVE'),
('Cochin Port', 'India', 'Kochi', 'INCOK', '+914842666400', 'ACTIVE'),
('Kolkata Port', 'India', 'Kolkata', 'INCCU', '+913322304345', 'ACTIVE');

INSERT INTO vessels (vessel_name, imo_number, vessel_type, capacity, current_port_id, status, owner_company) VALUES
('MV Ocean Pride', 'IMO9234567', 'CONTAINER_SHIP', 52000.00, 1, 'AVAILABLE', 'BlueWave Shipping Ltd'),
('MV Eastern Star', 'IMO9345678', 'BULK_CARRIER', 78000.00, 2, 'DOCKED', 'Eastern Marine Logistics'),
('MT Liquid Gold', 'IMO9456789', 'TANKER', 61000.00, 3, 'MAINTENANCE', 'Harbor Tankers Pvt Ltd'),
('MV Coastal Runner', 'IMO9567890', 'CARGO_SHIP', 23000.00, 4, 'AVAILABLE', 'Coastal Freight Lines');

INSERT INTO cargo (cargo_name, cargo_type, description, weight, quantity, source_port_id, destination_port_id, customer_id, cargo_status) VALUES
('Electronics Container Lot A', 'CONTAINER', 'Consumer electronics packed in sealed containers', 12500.00, 12, 1, 2, 1, 'REGISTERED'),
('Rice Bulk Shipment', 'BULK', 'Export quality rice sacks', 32000.00, 800, 2, 3, 2, 'REGISTERED'),
('Medical Refrigerated Cargo', 'PERISHABLE', 'Temperature-sensitive medical supplies', 4200.00, 100, 3, 1, 3, 'REGISTERED');

INSERT INTO shipments (
    tracking_number,
    customer_id,
    cargo_id,
    vessel_id,
    source_port_id,
    destination_port_id,
    shipment_date,
    expected_delivery_date,
    shipment_status
) VALUES
('SHP-2026-00001', 1, 1, 1, 1, 2, '2026-08-10', '2026-08-18', 'LOADED'),
('SHP-2026-00002', 2, 2, NULL, 2, 3, '2026-08-12', '2026-08-22', 'BOOKED');

UPDATE cargo SET shipment_id = 1, cargo_status = 'LOADED' WHERE id = 1;
UPDATE cargo SET shipment_id = 2 WHERE id = 2;
UPDATE vessels SET status = 'IN_TRANSIT' WHERE id = 1;

INSERT INTO shipment_status_history (shipment_id, status, remarks, changed_by) VALUES
(1, 'BOOKED', 'Shipment created by admin.', 1),
(1, 'CARGO_RECEIVED', 'Cargo received at source port.', 2),
(1, 'LOADED', 'Cargo loaded onto MV Ocean Pride.', 2),
(2, 'BOOKED', 'Shipment booked, awaiting vessel assignment.', 1);

-- Useful dashboard and report queries
SELECT COUNT(*) AS total_vessels FROM vessels;
SELECT status, COUNT(*) AS vessel_count FROM vessels GROUP BY status;
SELECT cargo_type, COUNT(*) AS cargo_count, SUM(weight) AS total_weight FROM cargo GROUP BY cargo_type;
SELECT shipment_status, COUNT(*) AS shipment_count FROM shipments GROUP BY shipment_status;
SELECT c.customer_name, COUNT(s.id) AS shipment_count
FROM customers c
LEFT JOIN shipments s ON s.customer_id = c.id
GROUP BY c.id, c.customer_name;
SELECT p.port_name, COUNT(s.id) AS outgoing_shipments
FROM ports p
LEFT JOIN shipments s ON s.source_port_id = p.id
GROUP BY p.id, p.port_name;
SELECT p.port_name, COUNT(s.id) AS incoming_shipments
FROM ports p
LEFT JOIN shipments s ON s.destination_port_id = p.id
GROUP BY p.id, p.port_name;