package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ReportsDao {

    public List<Object[]> getVesselReport() {
        String sql = "SELECT status, COUNT(*) AS vessel_count FROM vessels GROUP BY status";
        return executeReportQuery(sql, "status", "vessel_count");
    }

    public List<Object[]> getCargoReport() {
        String sql = "SELECT cargo_type, COUNT(*) AS cargo_count, SUM(weight) AS total_weight FROM cargo GROUP BY cargo_type";
        return executeReportQuery(sql, "cargo_type", "cargo_count", "total_weight");
    }

    public List<Object[]> getShipmentStatusReport() {
        String sql = "SELECT shipment_status, COUNT(*) AS shipment_count FROM shipments GROUP BY shipment_status";
        return executeReportQuery(sql, "shipment_status", "shipment_count");
    }

    public List<Object[]> getCustomerShipmentReport() {
        String sql = """
                SELECT c.customer_name, COUNT(s.id) AS shipment_count
                FROM customers c
                LEFT JOIN shipments s ON s.customer_id = c.id
                GROUP BY c.id, c.customer_name
                ORDER BY shipment_count DESC
                """;
        return executeReportQuery(sql, "customer_name", "shipment_count");
    }

    public List<Object[]> getPortShipmentsReport() {
        String sql = """
                SELECT
                    p.port_name,
                    (SELECT COUNT(s.id) FROM shipments s WHERE s.source_port_id = p.id) AS outgoing_shipments,
                    (SELECT COUNT(s.id) FROM shipments s WHERE s.destination_port_id = p.id) AS incoming_shipments
                FROM ports p
                GROUP BY p.id, p.port_name
                ORDER BY p.port_name
                """;
        return executeReportQuery(sql, "port_name", "outgoing_shipments", "incoming_shipments");
    }

    private List<Object[]> executeReportQuery(String sql, String... columns) {
        List<Object[]> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {

            while (rs.next()) {
                Object[] row = new Object[columns.length];
                for (int i = 0; i < columns.length; i++) {
                    row[i] = rs.getObject(columns[i]);
                }
                results.add(row);
            }
            return results;
        } catch (SQLException ex) {
            throw new DaoException("Failed to execute report query", ex);
        }
    }
}