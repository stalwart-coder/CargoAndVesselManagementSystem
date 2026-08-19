package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AnalyticsDao {

    public Map<String, Long> shipmentsPerStatus() {
        String sql = "SELECT shipment_status, COUNT(*) AS total FROM shipments GROUP BY shipment_status";
        return executeCountMap(sql);
    }

    public Map<String, Long> shipmentsPerMonth() {
        String sql = """
                SELECT DATE_FORMAT(shipment_date, '%Y-%m') AS month, COUNT(*) AS total
                FROM shipments
                GROUP BY DATE_FORMAT(shipment_date, '%Y-%m')
                ORDER BY month
                """;
        return executeCountMap(sql);
    }

    public Map<String, Long> cargoPerType() {
        String sql = "SELECT cargo_type, COUNT(*) AS total FROM cargo GROUP BY cargo_type";
        return executeCountMap(sql);
    }

    public Map<String, Long> vesselsPerStatus() {
        String sql = "SELECT status, COUNT(*) AS total FROM vessels GROUP BY status";
        return executeCountMap(sql);
    }

    public Map<String, Long> shipmentsPerCustomer() {
        String sql = """
                SELECT c.customer_name, COUNT(s.id) AS total
                FROM customers c
                LEFT JOIN shipments s ON s.customer_id = c.id
                GROUP BY c.id, c.customer_name
                ORDER BY total DESC
                """;
        return executeCountMap(sql);
    }

    public Map<String, Long> shipmentsPerPort() {
        String sql = """
                SELECT p.port_name,
                       (SELECT COUNT(s.id) FROM shipments s WHERE s.source_port_id = p.id) AS total
                FROM ports p
                WHERE (SELECT COUNT(s.id) FROM shipments s WHERE s.source_port_id = p.id) > 0
                ORDER BY total DESC
                """;
        return executeCountMap(sql);
    }

    public Map<String, Double> revenueByMonth() {
        String sql = """
                SELECT DATE_FORMAT(s.shipment_date, '%Y-%m') AS month,
                       COALESCE(SUM(c.weight * c.quantity), 0) AS total_weight
                FROM shipments s
                LEFT JOIN cargo c ON c.id = s.cargo_id
                GROUP BY DATE_FORMAT(s.shipment_date, '%Y-%m')
                ORDER BY month
                """;
        Map<String, Double> results = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                results.put(rs.getString("month"), rs.getDouble("total_weight"));
            }
            return results;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load revenue analytics", ex);
        }
    }

    public List<Object[]> shipmentsTimeline() {
        String sql = """
                SELECT
                    DATE_FORMAT(shipment_date, '%Y-%m') AS month,
                    COUNT(*) AS total_shipments,
                    COUNT(CASE WHEN shipment_status IN ('DELIVERED', 'OUT_FOR_DELIVERY', 'ARRIVED_AT_PORT') THEN 1 END) AS completed,
                    COUNT(CASE WHEN shipment_status IN ('PENDING', 'APPROVED', 'CARGO_RECEIVED', 'LOADED', 'IN_TRANSIT') THEN 1 END) AS in_progress,
                    COUNT(CASE WHEN shipment_status = 'CANCELLED' THEN 1 END) AS cancelled
                FROM shipments
                GROUP BY DATE_FORMAT(shipment_date, '%Y-%m')
                ORDER BY month
                """;
        List<Object[]> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                results.add(new Object[]{
                        rs.getString("month"),
                        rs.getLong("total_shipments"),
                        rs.getLong("completed"),
                        rs.getLong("in_progress"),
                        rs.getLong("cancelled")
                });
            }
            return results;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load shipment timeline", ex);
        }
    }

    public List<Object[]> cargoVolumeSummary() {
        String sql = """
                SELECT
                    cargo_type,
                    COUNT(*) AS cargo_count,
                    SUM(weight) AS total_weight,
                    AVG(weight) AS avg_weight
                FROM cargo
                GROUP BY cargo_type
                ORDER BY total_weight DESC
                """;
        List<Object[]> results = new ArrayList<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                results.add(new Object[]{
                        rs.getString("cargo_type"),
                        rs.getLong("cargo_count"),
                        rs.getDouble("total_weight"),
                        rs.getDouble("avg_weight")
                });
            }
            return results;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load cargo volume summary", ex);
        }
    }

    private Map<String, Long> executeCountMap(String sql) {
        Map<String, Long> results = new LinkedHashMap<>();
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            while (rs.next()) {
                results.put(rs.getString(1), rs.getLong(2));
            }
            return results;
        } catch (SQLException ex) {
            throw new DaoException("Failed to execute analytics query", ex);
        }
    }
}