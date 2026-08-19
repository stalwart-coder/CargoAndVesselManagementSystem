package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.PasswordResetToken;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Optional;

public class PasswordResetTokenDao {

    public PasswordResetToken create(PasswordResetToken token) {
        String sql = "INSERT INTO password_reset_tokens (user_id, token, expires_at, used) VALUES (?, ?, ?, ?)";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            statement.setLong(1, token.getUserId());
            statement.setString(2, token.getToken());
            statement.setTimestamp(3, Timestamp.valueOf(token.getExpiresAt()));
            statement.setBoolean(4, token.isUsed());
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    token.setId(keys.getLong(1));
                }
            }
            return token;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create password reset token", ex);
        }
    }

    public Optional<PasswordResetToken> findByToken(String token) {
        String sql = "SELECT * FROM password_reset_tokens WHERE token = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, token);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapToken(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find password reset token", ex);
        }
    }

    public boolean markAsUsed(long tokenId) {
        String sql = "UPDATE password_reset_tokens SET used = TRUE WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, tokenId);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to mark password reset token as used", ex);
        }
    }

    public boolean invalidateTokensForUser(long userId) {
        String sql = "UPDATE password_reset_tokens SET used = TRUE WHERE user_id = ? AND used = FALSE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, userId);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to invalidate password reset tokens", ex);
        }
    }

    public int deleteExpired() {
        String sql = "DELETE FROM password_reset_tokens WHERE expires_at < ? OR used = TRUE";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setTimestamp(1, Timestamp.valueOf(LocalDateTime.now()));
            return statement.executeUpdate();
        } catch (SQLException ex) {
            throw new DaoException("Failed to delete expired password reset tokens", ex);
        }
    }

    private PasswordResetToken mapToken(ResultSet rs) throws SQLException {
        return new PasswordResetToken(
                rs.getLong("id"),
                rs.getLong("user_id"),
                rs.getString("token"),
                SqlSupport.getLocalDateTime(rs, "expires_at"),
                rs.getBoolean("used"),
                SqlSupport.getLocalDateTime(rs, "created_at")
        );
    }
}