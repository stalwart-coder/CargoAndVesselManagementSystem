package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.Cargo;
import com.cargo.management.model.CargoStatus;
import com.cargo.management.model.CargoType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CargoDao {
    public List<Cargo> findAll() {
        String sql = "SELECT * FROM cargo ORDER BY created_at DESC";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Cargo> cargoItems = new ArrayList<>();
            while (rs.next()) {
                cargoItems.add(mapCargo(rs));
            }
            return cargoItems;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load cargo", ex);
        }
    }

    public Optional<Cargo> findById(Long id) {
        String sql = "SELECT * FROM cargo WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapCargo(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find cargo by id", ex);
        }
    }


    public Cargo create(Cargo cargo) {
        String sql = """
                INSERT INTO cargo (
                    cargo_name, cargo_type, description, weight, quantity,
                    source_port_id, destination_port_id, customer_id, cargo_status
                ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindCargo(statement, cargo);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    cargo.setId(keys.getLong(1));
                }
            }
            return cargo;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create cargo", ex);
        }
    }

    public boolean update(Cargo cargo) {
        String sql = """
                UPDATE cargo SET
                    cargo_name = ?, cargo_type = ?, description = ?, weight = ?, quantity = ?,
                    source_port_id = ?, destination_port_id = ?, customer_id = ?, cargo_status = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindCargo(statement, cargo);
            statement.setLong(10, cargo.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update cargo", ex);
        }
    }

    public boolean updateStatus(long cargoId, CargoStatus status) {
        String sql = "UPDATE cargo SET cargo_status = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, cargoId);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update cargo status", ex);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM cargo WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to delete cargo", ex);
        }
    }

    public List<Cargo> search(String name, CargoType type, CargoStatus status) {
        StringBuilder sql = new StringBuilder("SELECT * FROM cargo WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (name != null && !name.isBlank()) {
            sql.append(" AND cargo_name LIKE ?");
            params.add("%" + name + "%");
        }
        if (type != null) {
            sql.append(" AND cargo_type = ?");
            params.add(type.name());
        }
        if (status != null) {
            sql.append(" AND cargo_status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY created_at DESC");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {

            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }

            List<Cargo> cargoItems = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    cargoItems.add(mapCargo(rs));
                }
            }
            return cargoItems;
        } catch (SQLException ex) {
            throw new DaoException("Failed to search cargo", ex);
        }
    }

    private void bindCargo(PreparedStatement statement, Cargo cargo) throws SQLException {
        statement.setString(1, cargo.getCargoName());
        statement.setString(2, cargo.getCargoType().name());
        statement.setString(3, cargo.getDescription());
        statement.setBigDecimal(4, cargo.getWeight());
        statement.setInt(5, cargo.getQuantity());
        statement.setLong(6, cargo.getSourcePortId());
        statement.setLong(7, cargo.getDestinationPortId());
        statement.setLong(8, cargo.getCustomerId());
        statement.setString(9, cargo.getCargoStatus().name());
    }

    private Cargo mapCargo(ResultSet rs) throws SQLException {
        return new Cargo(
                rs.getLong("id"),
                rs.getString("cargo_name"),
                CargoType.valueOf(rs.getString("cargo_type")),
                rs.getString("description"),
                rs.getBigDecimal("weight"),
                rs.getInt("quantity"),
                rs.getLong("source_port_id"),
                rs.getLong("destination_port_id"),
                rs.getLong("customer_id"),
                SqlSupport.getNullableLong(rs, "shipment_id"),
                CargoStatus.valueOf(rs.getString("cargo_status")),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }
}
