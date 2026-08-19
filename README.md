# Cargo and Vessel Management System

A complete Java desktop application for managing vessels, cargo, shipments, ports, customers, and shipment tracking using Java Swing, JDBC, and MySQL.

## Features

- **Login System** — ADMIN, OPERATOR, and CUSTOMER roles with SHA-256 password hashing and last login tracking
- **Password Reset** — Generate secure reset tokens with expiry, reset passwords
- **Dashboard** — Summary cards for vessels, cargo, shipments, customers, and ports
- **Vessel Management** — Full CRUD, search, filter by type/status, duplicate IMO validation
- **Cargo Management** — Full CRUD, search, filter by type/status, assignment to shipments
- **Customer Management** — Full CRUD with email and phone validation, linked user accounts
- **Port Management** — Full CRUD with UN/LOCODE validation
- **Shipment Management** — Full CRUD with tracking number generation, status updates, and history
- **Shipment Tracking** — Track by tracking number with full status history
- **Barcode/QR Code** — Generate and save QR codes and barcodes for tracking numbers
- **Reports** — Vessel, cargo, shipment, customer, and port reports via SQL
- **PDF/Excel Export** — Export any report or table data to PDF or Excel (XLSX) files
- **Email Notifications** — Automatic email notifications on shipment status changes
- **In-App Notifications** — Notification center for users with unread counts
- **Advanced Analytics** — Charting for shipments by status, month, customer, cargo type, and vessel status
- **Role-Based Access Control** — Fine-grained permissions for ADMIN, OPERATOR, and CUSTOMER roles
- **Audit Logging** — Login and critical action audit trails

## Technology Stack

- Java 17
- Maven
- JDBC
- MySQL 8
- Java Swing
- MySQL Connector/J 8.4.0
- ZXing (Barcode/QR generation)
- Apache POI (Excel export)
- Apache PDFBox (PDF export)
- Jakarta Mail (Email notifications)
- JUnit 5

## Architecture

```text
Java Swing UI
      |
Service Layer (validation, business rules, transactions)
      |
DAO Layer (JDBC with PreparedStatement)
      |
JDBC
      |
MySQL Database
```

## Project Structure

```text
src/main/java/com/cargo/management/
├── Main.java
├── config/DatabaseConnection.java
├── model/          (Vessel, Cargo, Customer, Port, Shipment, User, Notification, EmailSetting, PasswordResetToken, AuditLog, enums)
├── dao/            (VesselDao, CargoDao, CustomerDao, PortDao, ShipmentDao, DashboardDao, ReportsDao, UserDao, AnalyticsDao, NotificationDao, EmailSettingDao, PasswordResetTokenDao, AuditLogDao, DaoException, SqlSupport)
├── service/        (VesselService, CargoService, CustomerService, PortService, ShipmentService, AuthenticationService, PasswordService, DashboardService, PasswordResetService, EmailService, ExportService, AnalyticsService, BarcodeService, AccessControlService, NotificationService, ValidationException)
├── ui/             (LoginPanel, DashboardPanel, VesselPanel, CargoPanel, CustomerPanel, PortPanel, ShipmentPanel, ReportsPanel, TrackingPanel, NotificationsPanel, AnalyticsPanel, PasswordResetDialog, dialogs)
└── util/
```

## Database Schema

The `database.sql` file creates the `cargo_vessel_management` database with:

- `users` — username/password/role/last_login
- `customers` — customer contact details, linked user accounts
- `ports` — port details with UN/LOCODE
- `vessels` — vessel details with IMO number and capacity
- `cargo` — cargo details linked to customers and ports
- `shipments` — shipments linking customers, cargo, vessels, and ports
- `shipment_status_history` — audit trail of shipment status changes
- `notifications` — in-app user notifications
- `password_reset_tokens` — secure password reset tokens with expiry
- `email_settings` — SMTP email configuration
- `audit_logs` — action audit trail for security tracking

Run `database_upgrade.sql` after `database.sql` to add all enhanced features.

Relationships:

```text
Customer
   |
   └── Shipments
          |
          ├── Cargo
          |
          ├── Vessel
          |
          ├── Source Port
          |
          ├── Destination Port
          |
          └── Status History
```

## Setup Instructions

### 1. Prerequisites

- Java 17+
- Maven 3.8+
- MySQL 8+

### 2. Create the Database

Open MySQL Command Line or Workbench and run:

```sql
SOURCE database.sql;
SOURCE database_upgrade.sql;
```

This creates the database, tables, constraints, indexes, and sample data.

### 3. Configure MySQL Connection

Edit `src/main/java/com/cargo/management/config/DatabaseConnection.java` to set your MySQL credentials, or set environment variables:

```text
CARGO_DB_URL
CARGO_DB_USER
CARGO_DB_PASSWORD
```

### 4. Configure Email Settings (Optional)

For email notifications, set the SMTP settings in the `email_settings` table:

```sql
USE cargo_vessel_management;
UPDATE email_settings SET
    smtp_host = 'smtp.gmail.com',
    smtp_port = 587,
    username = 'your-email@gmail.com',
    password = 'your-app-password',
    from_address = 'your-email@gmail.com',
    from_name = 'Cargo Management System',
    use_tls = TRUE,
    shipment_status_enabled = TRUE
WHERE id = 1;
```

### 5. Build the Project

```powershell
mvn clean compile
```

### 6. Run the Application

```powershell
mvn exec:java
```

Or without Maven:

```powershell
$sources = Get-ChildItem -Recurse src/main/java -Filter *.java | ForEach-Object { $_.FullName }
javac -cp "$env:USERPROFILE\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar" -d target/classes $sources
java -cp "target/classes;$env:USERPROFILE\.m2\repository\com\mysql\mysql-connector-j\8.4.0\mysql-connector-j-8.4.0.jar" com.cargo.management.Main
```

### 7. Verify Database Connection (Console Check)

```powershell
mvn exec:java -Dexec.args="--check"
```

## Default Login Credentials

| Username | Password     | Role      |
|----------|--------------|-----------|
| `admin`  | `admin123`   | ADMIN     |
| `operator` | `operator123` | OPERATOR |

- **ADMIN**: Full access to all modules including user management, email settings, and audit logs
- **OPERATOR**: Can manage customers, ports, vessels, cargo, shipments, update statuses, generate barcodes, view reports/analytics
- **CUSTOMER**: Can view their own shipments, track shipments, view reports, receive notifications

## New Features

### Password Reset
- Click "Forgot Password?" on the login screen
- Enter username to request a reset token (valid 30 minutes)
- Enter the token with a new password to reset

### PDF/Excel Export
- Reports panel and Analytics panel have "Export PDF" and "Export Excel" buttons
- Exports are saved to the `exports/` directory

### Barcode/QR Codes
- In the Tracking panel, track a shipment then click "QR / Barcode"
- View or save QR code/barcode as PNG images (saved to `barcodes/` directory)

### Email Notifications
- Configure SMTP in `email_settings` table
- Customers automatically receive email on shipment status changes
- Password reset emails are also supported

### Advanced Analytics
- Analytics tab with bar charts for shipments by status, month, customer, cargo type, and vessel status
- Export chart data to PDF/Excel

### Role-Based Access
- Fine-grained permission system via AccessControlService
- Tabs are conditionally visible based on role permissions

### Notifications
- In-app notification center accessible from the header
- Unread notification count badge
- Mark individual or all notifications as read

### Audit Logging
- User logins are recorded
- Shipment status changes and cancellations are logged
- View audit logs from the notifications dialog (ADMIN only)

## Screenshots

*(Screenshots to be added)*