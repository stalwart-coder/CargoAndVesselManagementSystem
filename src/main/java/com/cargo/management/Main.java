package com.cargo.management;

import com.cargo.management.dao.DaoException;
import com.cargo.management.service.DashboardService;
import com.cargo.management.service.DashboardSummary;
import com.cargo.management.ui.AppFrame;

public class Main {
    public static void main(String[] args) {
        if (args.length == 0) {
            AppFrame.open();
            return;
        }

        if (!"--check".equals(args[0])) {
            System.out.println("Usage: java com.cargo.management.Main [--check]");
            return;
        }

        DashboardService dashboardService = new DashboardService();

        System.out.println("Cargo and Vessel Management System - Phase 4 Swing UI");

        try {
            DashboardSummary summary = dashboardService.getSummary();
            System.out.println("Users: " + summary.getUsers());
            System.out.println("Customers: " + summary.getCustomers());
            System.out.println("Ports: " + summary.getPorts());
            System.out.println("Vessels: " + summary.getVessels());
            System.out.println("Cargo records: " + summary.getCargo());
            System.out.println("Shipments: " + summary.getShipments());
            System.out.println("Shipments by status: " + summary.getShipmentsByStatus());
            System.out.println("Database connection: OK");
        } catch (DaoException ex) {
            System.err.println("Database connection failed.");
            System.err.println("Check MySQL is running and database.sql has been executed.");
            System.err.println("Details: " + ex.getMessage());
            if (ex.getCause() != null) {
                System.err.println("Cause: " + ex.getCause().getMessage());
            }
        }
    }
}
