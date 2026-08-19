package com.cargo.management.model;

import java.time.LocalDateTime;

public class ShipmentStatusHistory {
    private Long id;
    private Long shipmentId;
    private ShipmentStatus status;
    private String remarks;
    private Long changedBy;
    private LocalDateTime changedAt;

    public ShipmentStatusHistory() {
    }

    public ShipmentStatusHistory(Long id, Long shipmentId, ShipmentStatus status, String remarks,
                                 Long changedBy, LocalDateTime changedAt) {
        this.id = id;
        this.shipmentId = shipmentId;
        this.status = status;
        this.remarks = remarks;
        this.changedBy = changedBy;
        this.changedAt = changedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getShipmentId() {
        return shipmentId;
    }

    public void setShipmentId(Long shipmentId) {
        this.shipmentId = shipmentId;
    }

    public ShipmentStatus getStatus() {
        return status;
    }

    public void setStatus(ShipmentStatus status) {
        this.status = status;
    }

    public String getRemarks() {
        return remarks;
    }

    public void setRemarks(String remarks) {
        this.remarks = remarks;
    }

    public Long getChangedBy() {
        return changedBy;
    }

    public void setChangedBy(Long changedBy) {
        this.changedBy = changedBy;
    }

    public LocalDateTime getChangedAt() {
        return changedAt;
    }

    public void setChangedAt(LocalDateTime changedAt) {
        this.changedAt = changedAt;
    }
}
