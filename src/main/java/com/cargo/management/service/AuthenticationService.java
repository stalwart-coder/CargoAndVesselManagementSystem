package com.cargo.management.service;

import com.cargo.management.dao.AuditLogDao;
import com.cargo.management.dao.UserDao;
import com.cargo.management.model.AuditLog;
import com.cargo.management.model.User;

import java.util.Optional;

public class AuthenticationService {
    private final UserDao userDao;
    private final PasswordService passwordService;
    private final AuditLogDao auditLogDao;

    public AuthenticationService() {
        this(new UserDao(), new PasswordService());
    }

    public AuthenticationService(UserDao userDao, PasswordService passwordService) {
        this.userDao = userDao;
        this.passwordService = passwordService;
        this.auditLogDao = new AuditLogDao();
    }

    public Optional<User> login(String username, String password) {
        if (username == null || username.isBlank()) {
            throw new ValidationException("Username is required");
        }
        if (password == null || password.isBlank()) {
            throw new ValidationException("Password is required");
        }

        Optional<User> user = userDao.findByUsername(username.trim());
        if (user.isEmpty() || !user.get().isActive()) {
            return Optional.empty();
        }

        boolean authenticated = passwordService.matches(password, user.get().getPasswordHash());
        if (authenticated) {
            userDao.updateLastLogin(user.get().getId());
            try {
                AuditLog log = new AuditLog();
                log.setUserId(user.get().getId());
                log.setAction("LOGIN");
                log.setEntityType("USER");
                log.setEntityId(user.get().getId());
                log.setDetails("User logged in successfully");
                auditLogDao.create(log);
            } catch (Exception e) {
                System.err.println("Failed to create login audit log: " + e.getMessage());
            }
        }
        return authenticated ? user : Optional.empty();
    }
}