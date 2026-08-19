package com.cargo.management.dao;

import java.sql.SQLException;

public class DaoException extends RuntimeException {
    public DaoException(String message, Throwable cause) {
        super(message, cause);
    }

    /**
     * Translates a SQLException into a user-friendly message.
     * Handles duplicate key violations, foreign key violations, and other common errors.
     */
    public static DaoException from(String context, SQLException ex) {
        String message = translateSqlError(ex);
        return new DaoException(context + ": " + message, ex);
    }

    private static String translateSqlError(SQLException ex) {
        int errorCode = ex.getErrorCode();
        String sqlState = ex.getSQLState();

        // MySQL error 1062: Duplicate entry
        if (errorCode == 1062 || "23000".equals(sqlState) && ex.getMessage() != null && ex.getMessage().contains("Duplicate")) {
            return "A record with the same unique value already exists. Please check for duplicates.";
        }
        // MySQL error 1451: Cannot delete or update a parent row (foreign key constraint)
        if (errorCode == 1451 || "23000".equals(sqlState) && ex.getMessage() != null && ex.getMessage().contains("foreign key")) {
            return "This record is referenced by other records and cannot be deleted.";
        }
        // MySQL error 1452: Cannot add or update a child row (foreign key constraint fails)
        if (errorCode == 1452) {
            return "The referenced record does not exist. Please check the related data.";
        }
        // MySQL error 1049: Unknown database
        if (errorCode == 1049) {
            return "Database not found. Please run database.sql to create it.";
        }
        // MySQL error 1045: Access denied
        if (errorCode == 1045) {
            return "Database access denied. Please check your MySQL credentials.";
        }
        // MySQL error 0 / 08001: Connection refused
        if (errorCode == 0 && "08001".equals(sqlState)) {
            return "Could not connect to MySQL. Please ensure MySQL is running.";
        }
        // MySQL error 1040: Too many connections
        if (errorCode == 1040) {
            return "Too many database connections. Please try again later.";
        }

        return ex.getMessage();
    }
}