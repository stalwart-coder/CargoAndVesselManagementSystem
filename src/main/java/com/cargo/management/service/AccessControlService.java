package com.cargo.management.service;

import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class AccessControlService {

    public enum Permission {
        MANAGE_USERS,
        MANAGE_CUSTOMERS,
        MANAGE_PORTS,
        MANAGE_VESSELS,
        MANAGE_CARGO,
        MANAGE_SHIPMENTS,
        VIEW_ALL_SHIPMENTS,
        VIEW_OWN_SHIPMENTS,
        UPDATE_SHIPMENT_STATUS,
        APPROVE_SHIPMENTS,
        VIEW_REPORTS,
        EXPORT_REPORTS,
        VIEW_ANALYTICS,
        MANAGE_EMAIL_SETTINGS,
        VIEW_AUDIT_LOGS,
        GENERATE_BARCODES,
        MANAGE_NOTIFICATIONS
    }

    private static final Set<Permission> ADMIN_PERMISSIONS = EnumSet.allOf(Permission.class);

    private static final Set<Permission> OPERATOR_PERMISSIONS = EnumSet.of(
            Permission.MANAGE_CUSTOMERS,
            Permission.MANAGE_PORTS,
            Permission.MANAGE_VESSELS,
            Permission.MANAGE_CARGO,
            Permission.MANAGE_SHIPMENTS,
            Permission.VIEW_ALL_SHIPMENTS,
            Permission.UPDATE_SHIPMENT_STATUS,
            Permission.VIEW_REPORTS,
            Permission.EXPORT_REPORTS,
            Permission.VIEW_ANALYTICS,
            Permission.GENERATE_BARCODES,
            Permission.MANAGE_NOTIFICATIONS
    );

    private static final Set<Permission> CUSTOMER_PERMISSIONS = EnumSet.of(
            Permission.VIEW_OWN_SHIPMENTS,
            Permission.VIEW_REPORTS,
            Permission.MANAGE_NOTIFICATIONS
    );

    public boolean hasPermission(User user, Permission permission) {
        if (user == null || user.getRole() == null) {
            return false;
        }
        return switch (user.getRole()) {
            case ADMIN -> ADMIN_PERMISSIONS.contains(permission);
            case OPERATOR -> OPERATOR_PERMISSIONS.contains(permission);
            case CUSTOMER -> CUSTOMER_PERMISSIONS.contains(permission);
        };
    }

    public boolean hasAnyPermission(User user, Permission... permissions) {
        if (user == null) return false;
        return Arrays.stream(permissions).anyMatch(p -> hasPermission(user, p));
    }

    public boolean hasAllPermissions(User user, Permission... permissions) {
        if (user == null) return false;
        return Arrays.stream(permissions).allMatch(p -> hasPermission(user, p));
    }

    public List<Permission> getPermissionsForRole(UserRole role) {
        return switch (role) {
            case ADMIN -> List.copyOf(ADMIN_PERMISSIONS);
            case OPERATOR -> List.copyOf(OPERATOR_PERMISSIONS);
            case CUSTOMER -> List.copyOf(CUSTOMER_PERMISSIONS);
        };
    }

    public boolean canManage(User user, String entityType) {
        return switch (entityType) {
            case "USER" -> hasPermission(user, Permission.MANAGE_USERS);
            case "CUSTOMER" -> hasPermission(user, Permission.MANAGE_CUSTOMERS);
            case "PORT" -> hasPermission(user, Permission.MANAGE_PORTS);
            case "VESSEL" -> hasPermission(user, Permission.MANAGE_VESSELS);
            case "CARGO" -> hasPermission(user, Permission.MANAGE_CARGO);
            case "SHIPMENT" -> hasPermission(user, Permission.MANAGE_SHIPMENTS);
            default -> false;
        };
    }
}