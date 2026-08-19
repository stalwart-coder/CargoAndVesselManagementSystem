package com.cargo.management.service;

import com.cargo.management.dao.CustomerDao;
import com.cargo.management.dao.EmailSettingDao;
import com.cargo.management.dao.UserDao;
import com.cargo.management.model.Customer;
import com.cargo.management.model.EmailSetting;
import com.cargo.management.model.Shipment;
import com.cargo.management.model.User;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import java.util.Optional;
import java.util.Properties;

public class EmailService {
    private final EmailSettingDao emailSettingDao;
    private final CustomerDao customerDao;
    private final UserDao userDao;

    public EmailService() {
        this(new EmailSettingDao(), new CustomerDao(), new UserDao());
    }

    public EmailService(EmailSettingDao emailSettingDao, CustomerDao customerDao, UserDao userDao) {
        this.emailSettingDao = emailSettingDao;
        this.customerDao = customerDao;
        this.userDao = userDao;
    }

    /**
     * Sends a shipment status change notification email to the customer attached to the shipment.
     */
    public boolean sendShipmentStatusEmail(Shipment shipment, String oldStatus, String newStatus) {
        try {
            Optional<EmailSetting> settingsOpt = emailSettingDao.findFirst();
            if (settingsOpt.isEmpty() || !settingsOpt.get().isShipmentStatusEnabled()) {
                return false;
            }

            EmailSetting settings = settingsOpt.get();

            // Get customer email
            Customer customer = customerDao.findById(shipment.getCustomerId())
                    .orElse(null);
            if (customer == null || customer.getEmail() == null || customer.getEmail().isBlank()) {
                return false;
            }

            String subject = "Shipment Status Update - " + shipment.getTrackingNumber();
            String body = buildStatusEmailBody(shipment, oldStatus, newStatus, customer.getCustomerName());

            return sendEmail(settings, customer.getEmail(), subject, body);
        } catch (Exception e) {
            System.err.println("Failed to send shipment status email: " + e.getMessage());
            return false;
        }
    }

    /**
     * Sends a password reset email to the specified user.
     */
    public boolean sendPasswordResetEmail(User user, String resetToken) {
        try {
            Optional<EmailSetting> settingsOpt = emailSettingDao.findFirst();
            if (settingsOpt.isEmpty()) {
                return false;
            }

            EmailSetting settings = settingsOpt.get();

            // Find user's email (via customer record for CUSTOMER role, or use username for others)
            String toEmail = null;
            if (user.getRole() != null) {
                Optional<Customer> customer = customerDao.findAll().stream()
                        .filter(c -> user.getId() != null && user.getId().equals(c.getUserId()))
                        .findFirst();
                if (customer.isPresent() && customer.get().getEmail() != null) {
                    toEmail = customer.get().getEmail();
                }
            }
            if (toEmail == null) {
                // Fall back to username as email if it looks like an email
                if (user.getUsername() != null && user.getUsername().contains("@")) {
                    toEmail = user.getUsername();
                }
            }
            if (toEmail == null || toEmail.isBlank()) {
                return false;
            }

            String subject = "Password Reset Request";
            String body = "Hello " + user.getUsername() + ",\n\n"
                    + "A password reset was requested for your account.\n\n"
                    + "Your password reset token is: " + resetToken + "\n\n"
                    + "This token is valid for 30 minutes. If you did not request this, "
                    + "please ignore this email.\n\n"
                    + "Regards,\nCargo and Vessel Management System";

            return sendEmail(settings, toEmail, subject, body);
        } catch (Exception e) {
            System.err.println("Failed to send password reset email: " + e.getMessage());
            return false;
        }
    }

    private boolean sendEmail(EmailSetting settings, String toEmail, String subject, String body) {
        Properties props = new Properties();
        props.put("mail.smtp.host", settings.getSmtpHost());
        props.put("mail.smtp.port", String.valueOf(settings.getSmtpPort()));
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", String.valueOf(settings.isUseTls()));

        Session session;
        if (settings.getUsername() != null && !settings.getUsername().isBlank()
                && settings.getPassword() != null && !settings.getPassword().isBlank()) {
            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(settings.getUsername(), settings.getPassword());
                }
            });
        } else {
            session = Session.getInstance(props);
        }

        try {
            MimeMessage message = new MimeMessage(session);
            message.setFrom(new InternetAddress(settings.getFromAddress(), settings.getFromName()));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(toEmail));
            message.setSubject(subject);
            message.setText(body);
            Transport.send(message);
            return true;
        } catch (MessagingException | java.io.UnsupportedEncodingException e) {
            System.err.println("Failed to send email: " + e.getMessage());
            return false;
        }
    }

    private String buildStatusEmailBody(Shipment shipment, String oldStatus, String newStatus, String customerName) {
        StringBuilder body = new StringBuilder();
        body.append("Dear ").append(customerName).append(",\n\n");
        body.append("The status of your shipment has been updated.\n\n");
        body.append("Shipment Tracking Number: ").append(shipment.getTrackingNumber()).append("\n");
        if (oldStatus != null) {
            body.append("Previous Status: ").append(oldStatus).append("\n");
        }
        body.append("Current Status: ").append(newStatus).append("\n");
        body.append("Shipment Date: ").append(shipment.getShipmentDate()).append("\n");
        body.append("Expected Delivery Date: ").append(shipment.getExpectedDeliveryDate()).append("\n\n");

        if ("DELIVERED".equals(newStatus)) {
            body.append("Your shipment has been delivered successfully. Thank you for using our service!\n\n");
        } else if ("CANCELLED".equals(newStatus)) {
            body.append("Your shipment has been cancelled. Please contact our support team for more details.\n\n");
        } else {
            body.append("You can track your shipment at any time using the tracking number provided.\n\n");
        }

        body.append("Regards,\nCargo and Vessel Management System");
        return body.toString();
    }
}