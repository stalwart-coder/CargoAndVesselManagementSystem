package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.EmailSetting;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class EmailSettingDao {

    public Optional<EmailSetting> findFirst() {
        String sql = "SELECT * FROM email_settings ORDER BY id LIMIT 1";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            return rs.next() ? Optional.of(mapEmailSetting(rs)) : Optional.empty();
        } catch (SQLException ex) {
            throw new DaoException("Failed to load email settings", ex);
        }
    }

    public boolean update(EmailSetting setting) {
        String sql = """
                UPDATE email_settings SET
                    smtp_host = ?, smtp_port = ?, username = ?, password = ?,
                    from_address = ?, from_name = ?, use_tls = ?, shipment_status_enabled = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, setting.getSmtpHost());
            statement.setInt(2, setting.getSmtpPort());
            statement.setString(3, setting.getUsername());
            statement.setString(4, setting.getPassword());
            statement.setString(5, setting.getFromAddress());
            statement.setString(6, setting.getFromName());
            statement.setBoolean(7, setting.isUseTls());
            statement.setBoolean(8, setting.isShipmentStatusEnabled());
            statement.setLong(9, setting.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update email settings", ex);
        }
    }

    private EmailSetting mapEmailSetting(ResultSet rs) throws SQLException {
        return new EmailSetting(
                rs.getLong("id"),
                rs.getString("smtp_host"),
                rs.getInt("smtp_port"),
                rs.getString("username"),
                rs.getString("password"),
                rs.getString("from_address"),
                rs.getString("from_name"),
                rs.getBoolean("use_tls"),
                rs.getBoolean("shipment_status_enabled"),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }
}