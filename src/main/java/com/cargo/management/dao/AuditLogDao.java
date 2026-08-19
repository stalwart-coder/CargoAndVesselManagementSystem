package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.AuditLog;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class AuditLogDao {

    public AuditLog create(AuditLog log) {
        String sql = """
                INSERT INTO audit_logs (user_id, action, entity_type, entity_id, details, ip_address)
                VALUES (?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            if (log.getUserId() != null) {
                statement.setLong(1, log.getUserId());
            } else {
                statement.setNull(1, java.sql.Types.BIGINT);
            }
            statement.setString(2, log.getAction());
            statement.setString(3, log.getEntityType());
            if (log.getEntityId() != null) {
                statement.setLong(4, log.getEntityId());
            } else {
                statement.setNull(4, java.sql.Types.BIGINT);
            }
            statement.setString(5, log.getDetails());
            statement.setString(6, log.getIpAddress());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    log.setId(keys.getLong(1));
                }
            }
            return log;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create audit log", ex);
        }
    }

    public List<AuditLog> findRecent(int limit) {
        String sql = "SELECT * FROM audit_logs ORDER BY created_at DESC LIMIT ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, limit);
            try (ResultSet rs = statement.executeQuery()) {
                List<AuditLog> logs = new ArrayList<>();
                while (rs.next()) {
                    logs.add(mapAuditLog(rs));
                }
                return logs;
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to load audit logs", ex);
        }
    }

    public List<AuditLog> findByUser(long userId, int limit) {
        String sql = "SELECT * FROM audit_logs WHERE user_id = ? ORDER BY created_at DESC LIMIT ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            statement.setInt(2, limit);
            try (ResultSet rs = statement.executeQuery()) {
                List<AuditLog> logs = new ArrayList<>();
                while (rs.next()) {
                    logs.add(mapAuditLog(rs));
                }
                return logs;
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to load audit logs by user", ex);
        }
    }

    public List<AuditLog> findByAction(String action, int limit) {
        String sql = "SELECT * FROM audit_logs WHERE action LIKE ? ORDER BY created_at DESC LIMIT ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, "%" + action + "%");
            statement.setInt(2, limit);
            try (ResultSet rs = statement.executeQuery()) {
                List<AuditLog> logs = new ArrayList<>();
                while (rs.next()) {
                    logs.add(mapAuditLog(rs));
                }
                return logs;
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to load audit logs by action", ex);
        }
    }

    private AuditLog mapAuditLog(ResultSet rs) throws SQLException {
        return new AuditLog(
                rs.getLong("id"),
                SqlSupport.getNullableLong(rs, "user_id"),
                rs.getString("action"),
                rs.getString("entity_type"),
                SqlSupport.getNullableLong(rs, "entity_id"),
                rs.getString("details"),
                rs.getString("ip_address"),
                SqlSupport.getLocalDateTime(rs, "created_at")
        );
    }
}