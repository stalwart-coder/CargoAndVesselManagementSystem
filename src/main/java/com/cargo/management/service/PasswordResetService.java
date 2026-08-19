package com.cargo.management.service;

import com.cargo.management.dao.PasswordResetTokenDao;
import com.cargo.management.dao.UserDao;
import com.cargo.management.model.PasswordResetToken;
import com.cargo.management.model.User;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.Optional;

public class PasswordResetService {
    private static final int TOKEN_EXPIRY_MINUTES = 30;
    private static final int TOKEN_BYTES = 32;

    private final PasswordResetTokenDao tokenDao;
    private final UserDao userDao;
    private final PasswordService passwordService;
    private final SecureRandom secureRandom = new SecureRandom();

    public PasswordResetService() {
        this(new PasswordResetTokenDao(), new UserDao(), new PasswordService());
    }

    public PasswordResetService(PasswordResetTokenDao tokenDao, UserDao userDao, PasswordService passwordService) {
        this.tokenDao = tokenDao;
        this.userDao = userDao;
        this.passwordService = passwordService;
    }

    /**
     * Generates a reset token for the given username. Returns Optional.empty() if user not found.
     */
    public Optional<String> generateResetToken(String username) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username is required");
        }

        Optional<User> user = userDao.findByUsername(username.trim());
        if (user.isEmpty() || !user.get().isActive()) {
            return Optional.empty();
        }

        tokenDao.invalidateTokensForUser(user.get().getId());

        byte[] randomBytes = new byte[TOKEN_BYTES];
        secureRandom.nextBytes(randomBytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(randomBytes);

        PasswordResetToken resetToken = new PasswordResetToken();
        resetToken.setUserId(user.get().getId());
        resetToken.setToken(token);
        resetToken.setExpiresAt(LocalDateTime.now().plusMinutes(TOKEN_EXPIRY_MINUTES));
        resetToken.setUsed(false);
        tokenDao.create(resetToken);

        return Optional.of(token);
    }

    public boolean isValidToken(String token) {
        if (token == null || token.isBlank()) {
            return false;
        }
        Optional<PasswordResetToken> resetToken = tokenDao.findByToken(token.trim());
        return resetToken.isPresent()
                && !resetToken.get().isUsed()
                && resetToken.get().getExpiresAt().isAfter(LocalDateTime.now());
    }

    public boolean resetPassword(String token, String newPassword) {
        if (token == null || token.isBlank()) {
            throw new ValidationException("Reset token is required");
        }
        if (newPassword == null || newPassword.isBlank()) {
            throw new ValidationException("New password is required");
        }
        if (newPassword.length() < 6) {
            throw new ValidationException("Password must be at least 6 characters");
        }

        Optional<PasswordResetToken> resetToken = tokenDao.findByToken(token.trim());
        if (resetToken.isEmpty() || resetToken.get().isUsed()) {
            throw new ValidationException("Invalid or already used reset token");
        }
        if (resetToken.get().getExpiresAt().isBefore(LocalDateTime.now())) {
            throw new ValidationException("Reset token has expired");
        }

        String hashed = passwordService.hashPassword(newPassword);
        boolean updated = userDao.updatePassword(resetToken.get().getUserId(), hashed);
        if (updated) {
            tokenDao.markAsUsed(resetToken.get().getId());
            tokenDao.invalidateTokensForUser(resetToken.get().getUserId());
        }
        return updated;
    }

    public void cleanupExpiredTokens() {
        tokenDao.deleteExpired();
    }
}