package com.cargo.management.service;

import com.cargo.management.dao.AuditLogDao;
import com.cargo.management.dao.CargoDao;
import com.cargo.management.dao.NotificationDao;
import com.cargo.management.dao.ShipmentDao;
import com.cargo.management.dao.VesselDao;
import com.cargo.management.model.AuditLog;
import com.cargo.management.model.Cargo;
import com.cargo.management.model.Notification;
import com.cargo.management.model.Shipment;
import com.cargo.management.model.ShipmentStatus;
import com.cargo.management.model.ShipmentStatusHistory;
import com.cargo.management.model.Vessel;
import com.cargo.management.model.VesselStatus;

import java.time.LocalDate;
import java.time.Year;
import java.util.List;
import java.util.Optional;

public class ShipmentService {
    private final ShipmentDao shipmentDao;
    private final CargoDao cargoDao;
    private final VesselDao vesselDao;
    private final EmailService emailService;
    private final NotificationDao notificationDao;
    private final AuditLogDao auditLogDao;

    public ShipmentService() {
        this(new ShipmentDao(), new CargoDao(), new VesselDao(), new EmailService());
    }

    public ShipmentService(ShipmentDao shipmentDao, CargoDao cargoDao, VesselDao vesselDao) {
        this(shipmentDao, cargoDao, vesselDao, new EmailService());
    }

    public ShipmentService(ShipmentDao shipmentDao, CargoDao cargoDao, VesselDao vesselDao, EmailService emailService) {
        this.shipmentDao = shipmentDao;
        this.cargoDao = cargoDao;
        this.vesselDao = vesselDao;
        this.emailService = emailService;
        this.notificationDao = new NotificationDao();
        this.auditLogDao = new AuditLogDao();
    }

    public List<Shipment> listShipments() {
        return shipmentDao.findAll();
    }

    public Shipment findShipmentById(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        return shipmentDao.findById(id)
                .orElseThrow(() -> new ValidationException("Shipment not found with id: " + id));
    }

    public Shipment findShipmentByTrackingNumber(String trackingNumber) {
        if (trackingNumber == null || trackingNumber.isBlank()) {
            throw new ValidationException("Tracking number is required");
        }
        return shipmentDao.findByTrackingNumber(trackingNumber.trim())
                .orElseThrow(() -> new ValidationException("Shipment not found with tracking number: " + trackingNumber));
    }

    public Shipment createShipment(Shipment shipment) {
        validateShipment(shipment);
        if (shipment.getShipmentStatus() == null) {
            shipment.setShipmentStatus(ShipmentStatus.PENDING);
        }
        if (shipment.getTrackingNumber() == null || shipment.getTrackingNumber().isBlank()) {
            shipment.setTrackingNumber(generateTrackingNumber());
        }
        return shipmentDao.create(shipment);
    }

    public boolean deleteShipment(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        return shipmentDao.delete(id);
    }

    public boolean assignVessel(Long shipmentId, Long vesselId, Long changedBy) {
        if (shipmentId == null || shipmentId <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        if (vesselId == null || vesselId <= 0) {
            throw new ValidationException("Vessel id must be positive");
        }

        Shipment shipment = findShipmentById(shipmentId);

        // 1. Vessel must exist and be available
        Vessel vessel = vesselDao.findById(vesselId)
                .orElseThrow(() -> new ValidationException("Vessel not found with id: " + vesselId));
        if (vessel.getStatus() != VesselStatus.AVAILABLE) {
            throw new ValidationException("Vessel is not available for assignment (current status: " + vessel.getStatus() + ")");
        }

        // 2. Cargo must exist and not already assigned
        Cargo cargo = cargoDao.findById(shipment.getCargoId())
                .orElseThrow(() -> new ValidationException("Cargo not found with id: " + shipment.getCargoId()));
        if (cargo.getShipmentId() != null && !cargo.getShipmentId().equals(shipmentId)) {
            throw new ValidationException("Cargo is already assigned to another shipment");
        }

        // 3. Cargo weight must not exceed vessel capacity
        if (cargo.getWeight() != null && vessel.getCapacity() != null
                && cargo.getWeight().compareTo(vessel.getCapacity()) > 0) {
            throw new ValidationException("Cargo weight (" + cargo.getWeight()
                    + ") exceeds vessel capacity (" + vessel.getCapacity() + ")");
        }

        // 4. Source and destination ports must be valid
        if (shipment.getSourcePortId() == null || shipment.getSourcePortId() <= 0) {
            throw new ValidationException("Source port is required");
        }
        if (shipment.getDestinationPortId() == null || shipment.getDestinationPortId() <= 0) {
            throw new ValidationException("Destination port is required");
        }

        return shipmentDao.assignVessel(shipmentId, vesselId, cargo.getId(), changedBy);
    }

    public boolean cancelShipment(Long shipmentId, String remarks, Long changedBy) {
        if (shipmentId == null || shipmentId <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        Shipment shipment = findShipmentById(shipmentId);
        if (shipment.getShipmentStatus() == ShipmentStatus.DELIVERED) {
            throw new ValidationException("Cannot cancel a delivered shipment");
        }
        if (shipment.getShipmentStatus() == ShipmentStatus.CANCELLED) {
            throw new ValidationException("Shipment is already cancelled");
        }
        boolean updated = shipmentDao.updateStatus(shipmentId, ShipmentStatus.CANCELLED, remarks, changedBy);
        if (updated) {
            try {
                emailService.sendShipmentStatusEmail(shipment, shipment.getShipmentStatus().name(), ShipmentStatus.CANCELLED.name());
            } catch (Exception e) {
                System.err.println("Failed to send cancellation notification email: " + e.getMessage());
            }
            createNotificationForCustomer(shipment, "Shipment " + shipment.getTrackingNumber() + " cancelled",
                    "Your shipment has been cancelled.");
            logAction(changedBy, "CANCEL_SHIPMENT", "SHIPMENT", shipmentId, "Shipment cancelled");
        }
        return updated;
    }

    public boolean updateStatus(long shipmentId, ShipmentStatus status, String remarks, Long changedBy) {
        if (shipmentId <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        if (status == null) {
            throw new ValidationException("Shipment status is required");
        }
        Shipment shipment = findShipmentById(shipmentId);
        ShipmentStatus oldStatus = shipment.getShipmentStatus();
        boolean updated = shipmentDao.updateStatus(shipmentId, status, remarks, changedBy);

        // Send email notification for status change
        if (updated && oldStatus != status) {
            try {
                emailService.sendShipmentStatusEmail(shipment, oldStatus.name(), status.name());
            } catch (Exception e) {
                System.err.println("Failed to send status notification email: " + e.getMessage());
            }
            // Create in-app notification for the customer if linked
            createNotificationForCustomer(shipment, "Shipment " + shipment.getTrackingNumber() + " status updated",
                    "Status changed from " + oldStatus + " to " + status);
            // Audit log
            logAction(changedBy, "UPDATE_STATUS", "SHIPMENT", shipmentId,
                    "Status changed from " + oldStatus + " to " + status);
        }
        return updated;
    }

    public List<ShipmentStatusHistory> listHistory(long shipmentId) {
        if (shipmentId <= 0) {
            throw new ValidationException("Shipment id must be positive");
        }
        return shipmentDao.findHistory(shipmentId);
    }

    public List<Shipment> searchShipments(String trackingNumber, ShipmentStatus status) {
        return shipmentDao.search(trackingNumber, status);
    }

    public String generateTrackingNumber() {
        return shipmentDao.getNextTrackingNumber(Year.now().getValue());
    }

    private void validateShipment(Shipment shipment) {
        if (shipment == null) {
            throw new ValidationException("Shipment is required");
        }
        requirePositive(shipment.getCustomerId(), "Customer is required");
        requirePositive(shipment.getCargoId(), "Cargo is required");
        requirePositive(shipment.getSourcePortId(), "Source port is required");
        requirePositive(shipment.getDestinationPortId(), "Destination port is required");
        if (shipment.getSourcePortId().equals(shipment.getDestinationPortId())) {
            throw new ValidationException("Source and destination ports must be different");
        }
        if (shipment.getShipmentDate() == null) {
            throw new ValidationException("Shipment date is required");
        }
        if (shipment.getExpectedDeliveryDate() == null) {
            throw new ValidationException("Expected delivery date is required");
        }
        if (shipment.getExpectedDeliveryDate().isBefore(shipment.getShipmentDate())) {
            throw new ValidationException("Expected delivery date cannot be before shipment date");
        }
    }

    private void createNotificationForCustomer(Shipment shipment, String title, String message) {
        try {
            // Find customer's linked user (if any)
            com.cargo.management.dao.CustomerDao customerDao = new com.cargo.management.dao.CustomerDao();
            customerDao.findById(shipment.getCustomerId())
                    .filter(c -> c.getUserId() != null)
                    .ifPresent(c -> {
                        try {
                            Notification notification = new Notification();
                            notification.setUserId(c.getUserId());
                            notification.setTitle(title);
                            notification.setMessage(message);
                            notification.setRead(false);
                            notificationDao.create(notification);
                        } catch (Exception e) {
                            System.err.println("Failed to create notification: " + e.getMessage());
                        }
                    });
        } catch (Exception e) {
            System.err.println("Failed to create notification: " + e.getMessage());
        }
    }

    private void logAction(Long userId, String action, String entityType, Long entityId, String details) {
        try {
            AuditLog log = new AuditLog();
            log.setUserId(userId);
            log.setAction(action);
            log.setEntityType(entityType);
            log.setEntityId(entityId);
            log.setDetails(details);
            auditLogDao.create(log);
        } catch (Exception e) {
            System.err.println("Failed to create audit log: " + e.getMessage());
        }
    }

    private void requirePositive(Long value, String message) {
        if (value == null || value <= 0) {
            throw new ValidationException(message);
        }
    }
}