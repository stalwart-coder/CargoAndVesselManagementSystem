package com.cargo.management.dao;

import com.cargo.management.config.DatabaseConnection;
import com.cargo.management.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CustomerDao {
    public List<Customer> findAll() {
        String sql = "SELECT * FROM customers ORDER BY customer_name";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet rs = statement.executeQuery()) {
            List<Customer> customers = new ArrayList<>();
            while (rs.next()) {
                customers.add(mapCustomer(rs));
            }
            return customers;
        } catch (SQLException ex) {
            throw new DaoException("Failed to load customers", ex);
        }
    }

    public Optional<Customer> findById(long id) {
        String sql = "SELECT * FROM customers WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(mapCustomer(rs)) : Optional.empty();
            }
        } catch (SQLException ex) {
            throw new DaoException("Failed to find customer", ex);
        }
    }

    public Customer create(Customer customer) {
        String sql = """
                INSERT INTO customers (user_id, customer_name, company_name, phone, email, address, city, country)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            bindCustomer(statement, customer);
            statement.executeUpdate();
            try (ResultSet keys = statement.getGeneratedKeys()) {
                if (keys.next()) {
                    customer.setId(keys.getLong(1));
                }
            }
            return customer;
        } catch (SQLException ex) {
            throw new DaoException("Failed to create customer", ex);
        }
    }

    public boolean update(Customer customer) {
        String sql = """
                UPDATE customers
                SET user_id = ?, customer_name = ?, company_name = ?, phone = ?, email = ?,
                    address = ?, city = ?, country = ?
                WHERE id = ?
                """;
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            bindCustomer(statement, customer);
            statement.setLong(9, customer.getId());
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to update customer", ex);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM customers WHERE id = ?";
        try (Connection connection = DatabaseConnection.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            return statement.executeUpdate() > 0;
        } catch (SQLException ex) {
            throw new DaoException("Failed to delete customer", ex);
        }
    }

    private void bindCustomer(PreparedStatement statement, Customer customer) throws SQLException {
        SqlSupport.setNullableLong(statement, 1, customer.getUserId());
        statement.setString(2, customer.getCustomerName());
        statement.setString(3, customer.getCompanyName());
        statement.setString(4, customer.getPhone());
        statement.setString(5, customer.getEmail());
        statement.setString(6, customer.getAddress());
        statement.setString(7, customer.getCity());
        statement.setString(8, customer.getCountry());
    }

    private Customer mapCustomer(ResultSet rs) throws SQLException {
        return new Customer(
                rs.getLong("id"),
                SqlSupport.getNullableLong(rs, "user_id"),
                rs.getString("customer_name"),
                rs.getString("company_name"),
                rs.getString("phone"),
                rs.getString("email"),
                rs.getString("address"),
                rs.getString("city"),
                rs.getString("country"),
                SqlSupport.getLocalDateTime(rs, "created_at"),
                SqlSupport.getLocalDateTime(rs, "updated_at")
        );
    }
}
