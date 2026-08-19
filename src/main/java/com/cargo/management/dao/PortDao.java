package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.Port;
import com.cargo.management.model.PortStatus;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PortDao {
    public List<Port> findAll() {
        String sql = "SELECT * FROM ports ORDER BY port_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Port> ports = new ArrayList<>();
            while (rs.next()) {
                ports.add(mapPort(rs));
            }
            return ports;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load ports", ex);
        }
    }

    public Optional<Port> findById(long id) {
        String sql = "SELECT * FROM ports WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapPort(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find port by id", ex);
        }
    }

    public Port create(Port port) {
        String sql = "INSERT INTO ports (port_name, country, city, un_locode, contact_number, status) VALUES (?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindPort(statement, port);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    port.setId(keys.getLong(1));
                }
            }
            return port;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create port", ex);
        }
    }

    public boolean update(Port port) {
        String sql = "UPDATE ports SET port_name = ?, country = ?, city = ?, un_locode = ?, contact_number = ?, status = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindPort(statement, port);
            statement.setLong(7, port.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update port", ex);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM ports WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to delete port", ex);
        }
    }

    public List<Port> search(String name, String country, String unLocode) {
        StringBuilder sql = new StringBuilder("SELECT * FROM ports WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (name != null && !name.isBlank()) {
            sql.append(" AND port_name LIKE ?");
            params.add("%" + name + "%");
        }
        if (country != null && !country.isBlank()) {
            sql.append(" AND country LIKE ?");
            params.add("%" + country + "%");
        }
        if (unLocode != null && !unLocode.isBlank()) {
            sql.append(" AND un_locode LIKE ?");
            params.add("%" + unLocode + "%");
        }
        sql.append(" ORDER BY port_name");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            List<Port> ports = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    ports.add(mapPort(rs));
                }
            }
            return ports;
        } catch (SQLException ex) {
            throw new DaoException("Failed to search ports", ex);
        }
    }

    private void bindPort(PreparedStatement statement, Port port) throws SQLException {
        statement.setString(1, port.getPortName());
        statement.setString(2, port.getCountry());
        statement.setString(3, port.getCity());
        statement.setString(4, port.getUnLocode());
        statement.setString(5, port.getContactNumber());
        statement.setString(6, port.getStatus().name());
    }

    private Port mapPort(ResultSet rs) throws SQLException {
        return new Port(
                rs.getLong("id"),

                rs.getString("port_name"),
                rs.getString("country"),
                rs.getString("city"),
                rs.getString("un_locode"),
                rs.getString("contact_number"),
                PortStatus.valueOf(rs.getString("status")),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }
}
