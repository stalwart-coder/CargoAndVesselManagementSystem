package com.cargo.management.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Vessel {
    private Long id;
    private String vesselName;
    private String imoNumber;
    private VesselType vesselType;
    private BigDecimal capacity;
    private Long currentPortId;
    private VesselStatus status;
    private String ownerCompany;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Vessel() {
    }

    public Vessel(Long id, String vesselName, String imoNumber, VesselType vesselType, BigDecimal capacity,
                  Long currentPortId, VesselStatus status, String ownerCompany,
                  LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.vesselName = vesselName;
        this.imoNumber = imoNumber;
        this.vesselType = vesselType;
        this.capacity = capacity;
        this.currentPortId = currentPortId;
        this.status = status;
        this.ownerCompany = ownerCompany;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getVesselName() {
        return vesselName;
    }

    public void setVesselName(String vesselName) {
        this.vesselName = vesselName;
    }

    public String getImoNumber() {
        return imoNumber;
    }

    public void setImoNumber(String imoNumber) {
        this.imoNumber = imoNumber;
    }

    public VesselType getVesselType() {
        return vesselType;
    }

    public void setVesselType(VesselType vesselType) {
        this.vesselType = vesselType;
    }

    public BigDecimal getCapacity() {
        return capacity;
    }

    public void setCapacity(BigDecimal capacity) {
        this.capacity = capacity;
    }

    public Long getCurrentPortId() {
        return currentPortId;
    }

    public void setCurrentPortId(Long currentPortId) {
        this.currentPortId = currentPortId;
    }

    public VesselStatus getStatus() {
        return status;
    }

    public void setStatus(VesselStatus status) {
        this.status = status;
    }

    public String getOwnerCompany() {
        return ownerCompany;
    }

    public void setOwnerCompany(String ownerCompany) {
        this.ownerCompany = ownerCompany;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
