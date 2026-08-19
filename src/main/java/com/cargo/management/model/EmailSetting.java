package com.cargo.management.model;

import java.time.LocalDateTime;

public class EmailSetting {
    private Long id;
    private String smtpHost;
    private int smtpPort;
    private String username;
    private String password;
    private String fromAddress;
    private String fromName;
    private boolean useTls;
    private boolean shipmentStatusEnabled;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public EmailSetting() {
    }

    public EmailSetting(Long id, String smtpHost, int smtpPort, String username, String password,
                        String fromAddress, String fromName, boolean useTls, boolean shipmentStatusEnabled,
                        LocalDateTime createdAt, LocalDateTime updatedAt) {
        this.id = id;
        this.smtpHost = smtpHost;
        this.smtpPort = smtpPort;
        this.username = username;
        this.password = password;
        this.fromAddress = fromAddress;
        this.fromName = fromName;
        this.useTls = useTls;
        this.shipmentStatusEnabled = shipmentStatusEnabled;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getSmtpHost() {
        return smtpHost;
    }

    public void setSmtpHost(String smtpHost) {
        this.smtpHost = smtpHost;
    }

    public int getSmtpPort() {
        return smtpPort;
    }

    public void setSmtpPort(int smtpPort) {
        this.smtpPort = smtpPort;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getFromAddress() {
        return fromAddress;
    }

    public void setFromAddress(String fromAddress) {
        this.fromAddress = fromAddress;
    }

    public String getFromName() {
        return fromName;
    }

    public void setFromName(String fromName) {
        this.fromName = fromName;
    }

    public boolean isUseTls() {
        return useTls;
    }

    public void setUseTls(boolean useTls) {
        this.useTls = useTls;
    }

    public boolean isShipmentStatusEnabled() {
        return shipmentStatusEnabled;
    }

    public void setShipmentStatusEnabled(boolean shipmentStatusEnabled) {
        this.shipmentStatusEnabled = shipmentStatusEnabled;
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