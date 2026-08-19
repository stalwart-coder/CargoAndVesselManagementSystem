package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

public class DashboardDao {
    public long countRows(String tableName) {
        if (!tableName.matches("[a-z_]+")) {
            throw new IllegalArgumentException("Invalid table name");
        }

        String sql = "SELECT COUNT(*) AS total FROM " + tableName;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            rs.next();
            return rs.getLong("total");
        } catch (SQLException ex) {
            throw new DaoException("Failed to count rows for " + tableName, ex);
        }
    }

    public Map<String, Long> countShipmentsByStatus() {
        String sql = "SELECT shipment_status, COUNT(*) AS total FROM shipments GROUP BY shipment_status";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            Map<String, Long> counts = new LinkedHashMap<>();
            while (rs.next()) {
                counts.put(rs.getString("shipment_status"), rs.getLong("total"));
            }
            return counts;
        } catch (SQLException ex) {
            throw new DaoException("Failed to count shipments by status", ex);
        }
    }
}
