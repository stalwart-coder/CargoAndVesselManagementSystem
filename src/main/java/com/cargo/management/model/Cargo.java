package com.cargo.management.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Cargo {
    private Long id;
    private String cargoName;
    private CargoType cargoType;
    private String description;
    private BigDecimal weight;
    private int quantity;
    private Long sourcePortId;
    private Long destinationPortId;
    private Long customerId;
    private Long shipmentId;
    private CargoStatus cargoStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Cargo() {
    }

    public Cargo(Long id, String cargoName, CargoType cargoType, String description, BigDecimal weight,
                 int quantity, Long sourcePortId, Long destinationPortId, Long customerId,
                 Long shipmentId, CargoStatus cargoStatus, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.cargoName = cargoName;
        this.cargoType = cargoType;
        this.description = description;
        this.weight = weight;
        this.quantity = quantity;
        this.sourcePortId = sourcePortId;
        this.destinationPortId = destinationPortId;
        this.customerId = customerId;
        this.shipmentId = shipmentId;
        this.cargoStatus = cargoStatus;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getCargoName() {
        return cargoName;
    }

    public void setCargoName(String cargoName) {
        this.cargoName = cargoName;
    }

    public CargoType getCargoType() {
        return cargoType;
    }

    public void setCargoType(CargoType cargoType) {
        this.cargoType = cargoType;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public BigDecimal getWeight() {
        return weight;
    }

    public void setWeight(BigDecimal weight) {
        this.weight = weight;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public Long getSourcePortId() {
        return sourcePortId;
    }

    public void setSourcePortId(Long sourcePortId) {
        this.sourcePortId = sourcePortId;
    }

    public Long getDestinationPortId() {
        return destinationPortId;
    }

    public void setDestinationPortId(Long destinationPortId) {
        this.destinationPortId = destinationPortId;
    }

    public Long getCustomerId() {
        return customerId;
    }

    public void setCustomerId(Long customerId) {
        this.customerId = customerId;
    }

    public Long getShipmentId() {
        return shipmentId;
    }

    public void setShipmentId(Long shipmentId) {
        this.shipmentId = shipmentId;
    }

    public CargoStatus getCargoStatus() {
        return cargoStatus;
    }

    public void setCargoStatus(CargoStatus cargoStatus) {
        this.cargoStatus = cargoStatus;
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
