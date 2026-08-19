package com.cargo.management.model;

import java.time.LocalDateTime;

public class Port {
    private Long id;
    private String portName;
    private String country;
    private String city;
    private String unLocode;
    private String contactNumber;
    private PortStatus status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Port() {
    }

    public Port(Long id, String portName, String country, String city, String unLocode,
                String contactNumber, PortStatus status, LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.portName = portName;
        this.country = country;
        this.city = city;
        this.unLocode = unLocode;
        this.contactNumber = contactNumber;
        this.status = status;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getPortName() {
        return portName;
    }

    public void setPortName(String portName) {
        this.portName = portName;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    public String getCity() {
        return city;
    }

    public void setCity(String city) {
        this.city = city;
    }

    public String getUnLocode() {
        return unLocode;
    }

    public void setUnLocode(String unLocode) {
        this.unLocode = unLocode;
    }

    public String getContactNumber() {
        return contactNumber;
    }

    public void setContactNumber(String contactNumber) {
        this.contactNumber = contactNumber;
    }

    public PortStatus getStatus() {
        return status;
    }

    public void setStatus(PortStatus status) {
        this.status = status;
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
