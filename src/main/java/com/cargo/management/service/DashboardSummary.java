package com.cargo.management.service;

import java.util.Map;

public class DashboardSummary {
    private final long users;
    private final long customers;
    private final long ports;
    private final long vessels;
    private final long cargo;
    private final long shipments;
    private final Map<String, Long> shipmentsByStatus;

    public DashboardSummary(long users, long customers, long ports, long vessels,
                            long cargo, long shipments, Map<String, Long> shipmentsByStatus) {
        this.users = users;
        this.customers = customers;
        this.ports = ports;
        this.vessels = vessels;
        this.cargo = cargo;
        this.shipments = shipments;
        this.shipmentsByStatus = Map.copyOf(shipmentsByStatus);
    }

    public long getUsers() {
        return users;
    }

    public long getCustomers() {
        return customers;
    }

    public long getPorts() {
        return ports;
    }

    public long getVessels() {
        return vessels;
    }

    public long getCargo() {
        return cargo;
    }

    public long getShipments() {
        return shipments;
    }

    public Map<String, Long> getShipmentsByStatus() {
        return shipmentsByStatus;
    }
}
