package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.Shipment;
import com.cargo.management.model.ShipmentStatus;
import com.cargo.management.model.ShipmentStatusHistory;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ShipmentDao {
    public List<Shipment> findAll() {
        String sql = "SELECT * FROM shipments ORDER BY shipment_date DESC, tracking_number";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Shipment> shipments = new ArrayList<>();
            while (rs.next()) {
                shipments.add(mapShipment(rs));
            }
            return shipments;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load shipments", ex);
        }
    }

    public Optional<Shipment> findById(long id) {
        String sql = "SELECT * FROM shipments WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapShipment(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find shipment by id", ex);
        }
    }

    public Optional<Shipment> findByTrackingNumber(String trackingNumber) {
        String sql = "SELECT * FROM shipments WHERE tracking_number = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, trackingNumber);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapShipment(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find shipment by tracking number", ex);
        }
    }

    public String getNextTrackingNumber(int year) {
        String sql = "SELECT tracking_number FROM shipments WHERE tracking_number LIKE ? ORDER BY tracking_number DESC LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "SHP-" + year + "-%");
            try (ResultSet rs = statement.executeQuery()) {
                if (rs.next()) {
                    String last = rs.getString("tracking_number");
                    int lastSeq = Integer.parseInt(last.substring(last.lastIndexOf('-') + 1));
                    return String.format("SHP-%d-%05d", year, lastSeq + 1);
                }
            }
            return String.format("SHP-%d-%05d", year, 1);
        } catch (SQLException ex) {
            throw new DaoException("Failed to generate tracking number", ex);
        }
    }

    public Shipment create(Shipment shipment) {
        String sql = """
                INSERT INTO shipments (
                    tracking_number, customer_id, cargo_id, vessel_id, source_port_id,
                    destination_port_id, shipment_date, expected_delivery_date,
                    actual_delivery_date, shipment_status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setString(1, shipment.getTrackingNumber());
            statement.setLong(2, shipment.getCustomerId());
            statement.setLong(3, shipment.getCargoId());
            SqlSupport.setNullableLong(statement, 4, shipment.getVesselId());
            statement.setLong(5, shipment.getSourcePortId());
            statement.setLong(6, shipment.getDestinationPortId());
            statement.setDate(7, Date.valueOf(shipment.getShipmentDate()));
            statement.setDate(8, Date.valueOf(shipment.getExpectedDeliveryDate()));
            SqlSupport.setNullableDate(statement, 9, shipment.getActualDeliveryDate());
            statement.setString(10, shipment.getShipmentStatus().name());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    shipment.setId(keys.getLong(1));
                }
            }
            return shipment;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create shipment", ex);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM shipments WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to delete shipment", ex);
        }
    }

    /**
     * Assigns a vessel to a shipment and updates related records in a single transaction:
     * - Shipment status -> LOADED
     * - Cargo status -> LOADED
     * - Vessel status -> IN_TRANSIT
     * - Cargo shipment_id -> shipment id
     * - Adds status history entry
     */
    public boolean assignVessel(long shipmentId, long vesselId, long cargoId, Long changedBy) {
        String updateShipmentSql = "UPDATE shipments SET vessel_id = ?, shipment_status = ? WHERE id = ?";
        String updateCargoSql = "UPDATE cargo SET cargo_status = ?, shipment_id = ? WHERE id = ?";
        String updateVesselSql = "UPDATE vessels SET status = ? WHERE id = ?";
        String historySql = """
                INSERT INTO shipment_status_history (shipment_id, status, remarks, changed_by)
                VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement updateShipment = connection.prepareStatement(updateShipmentSql);
                 PreparedStatement updateCargo = connection.prepareStatement(updateCargoSql);
                 PreparedStatement updateVessel = connection.prepareStatement(updateVesselSql);
                 PreparedStatement history = connection.prepareStatement(historySql)) {

                updateShipment.setLong(1, vesselId);
                updateShipment.setString(2, ShipmentStatus.LOADED.name());
                updateShipment.setLong(3, shipmentId);
                int shipmentRows = updateShipment.executeUpdate();

                updateCargo.setString(1, "LOADED");
                updateCargo.setLong(2, shipmentId);
                updateCargo.setLong(3, cargoId);
                int cargoRows = updateCargo.executeUpdate();

                updateVessel.setString(1, "IN_TRANSIT");
                updateVessel.setLong(2, vesselId);
                int vesselRows = updateVessel.executeUpdate();

                history.setLong(1, shipmentId);
                history.setString(2, ShipmentStatus.LOADED.name());
                history.setString(3, "Cargo loaded onto vessel and vessel assigned.");
                SqlSupport.setNullableLong(history, 4, changedBy);
                history.executeUpdate();

                if (shipmentRows == 0 || cargoRows == 0 || vesselRows == 0) {
                    connection.rollback();
                    return false;
                }

                connection.commit();
                return true;
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to assign vessel to shipment", ex);
        }
    }

    public boolean updateStatus(long shipmentId, ShipmentStatus status, String remarks, Long changedBy) {
        String updateSql = "UPDATE shipments SET shipment_status = ? WHERE id = ?";
        String historySql = """
                INSERT INTO shipment_status_history (shipment_id, status, remarks, changed_by)
                VALUES (?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection()) {
            connection.setAutoCommit(false);
            try (PreparedStatement update = connection.prepareStatement(updateSql);
                 PreparedStatement history = connection.prepareStatement(historySql)) {
                update.setString(1, status.name());
                update.setLong(2, shipmentId);
                boolean changed = update.executeUpdate() > 0;

                if (changed) {
                    history.setLong(1, shipmentId);
                    history.setString(2, status.name());
                    history.setString(3, remarks);
                    SqlSupport.setNullableLong(history, 4, changedBy);
                    history.executeUpdate();
                }

                connection.commit();
                return changed;
            } catch (SQLException ex) {
                connection.rollback();
                throw ex;
            } finally {
                connection.setAutoCommit(true);
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to update shipment status", ex);
        }
    }

    public List<ShipmentStatusHistory> findHistory(long shipmentId) {
        String sql = "SELECT * FROM shipment_status_history WHERE shipment_id = ? ORDER BY changed_at";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, shipmentId);
            try (ResultSet rs = statement.executeQuery()) {
                List<ShipmentStatusHistory> history = new ArrayList<>();
                while (rs.next()) {
                    history.add(mapHistory(rs));
                }
                return history;
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to load shipment history", ex);
        }
    }

    public List<Shipment> search(String trackingNumber, ShipmentStatus status) {
        StringBuilder sql = new StringBuilder("SELECT * FROM shipments WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (trackingNumber != null && !trackingNumber.isBlank()) {
            sql.append(" AND tracking_number LIKE ?");
            params.add("%" + trackingNumber + "%");
        }
        if (status != null) {
            sql.append(" AND shipment_status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY shipment_date DESC, tracking_number");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }

            List<Shipment> shipments = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    shipments.add(mapShipment(rs));
                }
            }
            return shipments;
        } catch (SQLException ex) {
            throw new DaoException("Failed to search shipments", ex);
        }
    }

    private Shipment mapShipment(ResultSet rs) throws SQLException {
        return new Shipment(
                rs.getLong("id"),
                rs.getString("tracking_number"),
                rs.getLong("customer_id"),
                rs.getLong("cargo_id"),
                SqlSupport.getNullableLong(rs, "vessel_id"),
                rs.getLong("source_port_id"),
                rs.getLong("destination_port_id"),
                SqlSupport.getLocalDate(rs, "shipment_date"),
                SqlSupport.getLocalDate(rs, "expected_delivery_date"),
                SqlSupport.getLocalDate(rs, "actual_delivery_date"),
                ShipmentStatus.valueOf(rs.getString("shipment_status")),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }

    private ShipmentStatusHistory mapHistory(ResultSet rs) throws SQLException {
        return new ShipmentStatusHistory(
                rs.getLong("id"),
                rs.getLong("shipment_id"),
                ShipmentStatus.valueOf(rs.getString("status")),
                rs.getString("remarks"),
                SqlSupport.getNullableLong(rs, "changed_by"),
                SqlSupport.getLocalDateTime(rs, "changed_at")
        );
    }
}