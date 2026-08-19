package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.Vessel;
import com.cargo.management.model.VesselStatus;
import com.cargo.management.model.VesselType;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class VesselDao {
    public List<Vessel> findAll() {
        String sql = "SELECT * FROM vessels ORDER BY vessel_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Vessel> vessels = new ArrayList<>();
            while (rs.next()) {
                vessels.add(mapVessel(rs));
            }
            return vessels;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to load vessels", ex);
        }
    }

    public Optional<Vessel> findById(long id) {
        String sql = "SELECT * FROM vessels WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapVessel(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw DaoException.from("Failed to find vessel by id", ex);
        }
    }

    public List<Vessel> findByStatus(VesselStatus status) {
        String sql = "SELECT * FROM vessels WHERE status = ? ORDER BY vessel_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            List<Vessel> vessels = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    vessels.add(mapVessel(rs));
                }
            }
            return vessels;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to find vessels by status", ex);
        }
    }

    public Vessel create(Vessel vessel) {
        String sql = "INSERT INTO vessels (vessel_name, imo_number, vessel_type, capacity, current_port_id, status, owner_company) VALUES (?, ?, ?, ?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindVessel(statement, vessel);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    vessel.setId(keys.getLong(1));
                }
            }
            return vessel;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to create vessel", ex);
        }
    }

    public boolean update(Vessel vessel) {
        String sql = "UPDATE vessels SET vessel_name = ?, imo_number = ?, vessel_type = ?, capacity = ?, current_port_id = ?, status = ?, owner_company = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindVessel(statement, vessel);
            statement.setLong(8, vessel.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to update vessel", ex);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM vessels WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to delete vessel", ex);
        }
    }

    public List<Vessel> search(String name, String imo, VesselType type, VesselStatus status) {
        StringBuilder sql = new StringBuilder("SELECT * FROM vessels WHERE 1=1");
        List<Object> params = new ArrayList<>();

        if (name != null && !name.isBlank()) {
            sql.append(" AND vessel_name LIKE ?");
            params.add("%" + name + "%");
        }
        if (imo != null && !imo.isBlank()) {
            sql.append(" AND imo_number LIKE ?");
            params.add("%" + imo + "%");
        }
        if (type != null) {
            sql.append(" AND vessel_type = ?");
            params.add(type.name());
        }
        if (status != null) {
            sql.append(" AND status = ?");
            params.add(status.name());
        }
        sql.append(" ORDER BY vessel_name");

        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql.toString())) {
            for (int i = 0; i < params.size(); i++) {
                statement.setObject(i + 1, params.get(i));
            }
            List<Vessel> vessels = new ArrayList<>();
            try (ResultSet rs = statement.executeQuery()) {
                while (rs.next()) {
                    vessels.add(mapVessel(rs));
                }
            }
            return vessels;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to search vessels", ex);
        }
    }

    public void updateStatus(Connection connection, long vesselId, VesselStatus status) throws SQLException {
        String sql = "UPDATE vessels SET status = ? WHERE id = ?";
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, vesselId);
            int affectedRows = statement.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Updating vessel status failed, no rows affected.");
            }
        }
    }

    public boolean updateStatus(long vesselId, VesselStatus status) {
        String sql = "UPDATE vessels SET status = ? WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setLong(2, vesselId);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw DaoException.from("Failed to update vessel status", ex);
        }
    }

    private void bindVessel(PreparedStatement statement, Vessel vessel) throws SQLException {
        statement.setString(1, vessel.getVesselName());
        statement.setString(2, vessel.getImoNumber());
        statement.setString(3, vessel.getVesselType().name());
        statement.setBigDecimal(4, vessel.getCapacity());
        SqlSupport.setNullableLong(statement, 5, vessel.getCurrentPortId());
        statement.setString(6, vessel.getStatus().name());
        statement.setString(7, vessel.getOwnerCompany());
    }

    private Vessel mapVessel(ResultSet rs) throws SQLException {
        return new Vessel(
                rs.getLong("id"),
                rs.getString("vessel_name"),
                rs.getString("imo_number"),
                VesselType.valueOf(rs.getString("vessel_type")),
                rs.getBigDecimal("capacity"),
                SqlSupport.getNullableLong(rs, "current_port_id"),
                VesselStatus.valueOf(rs.getString("status")),
                rs.getString("owner_company"),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }
}
