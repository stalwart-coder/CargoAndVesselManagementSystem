package com.cargo.management.service;

import com.cargo.management.dao.CustomerDao;
import com.cargo.management.dao.UserDao;
import com.cargo.management.model.Customer;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.service.PasswordService;

import java.util.List;
import java.util.Optional;

public class CustomerService {
    private final CustomerDao customerDao;
    private final UserDao userDao;
    private final PasswordService passwordService;

    public CustomerService() {
        this(new CustomerDao(), new UserDao(), new PasswordService());
    }

    public CustomerService(CustomerDao customerDao, UserDao userDao, PasswordService passwordService) {
        this.customerDao = customerDao;
        this.userDao = userDao;
        this.passwordService = passwordService;
    }

    public List<Customer> listCustomers() {
        return customerDao.findAll();
    }

    public Optional<Customer> findCustomer(long id) {
        return customerDao.findById(id);
    }

    public Customer findCustomerById(Long id) {
        if (id == null || id <= 0) {
            throw new ValidationException("Customer id must be positive");
        }
        return customerDao.findById(id)
                .orElseThrow(() -> new ValidationException("Customer not found with id: " + id));
    }

    public User createUser(User user) {
        return userDao.create(user);
    }

    public boolean updateUserPassword(long userId, String passwordHash) {
        return userDao.updatePassword(userId, passwordHash);
    }

    public Optional<User> findUserByUsername(String username) {
        return userDao.findByUsername(username);
    }

    public Customer createCustomer(Customer customer) {
        validateCustomer(customer);
        User user = new User();
        user.setUsername(customer.getEmail());
        user.setPasswordHash(passwordService.hashPassword("Rahul@123"));
        user.setRole(UserRole.CUSTOMER);
        user.setActive(true);
        User createdUser = createUser(user);
        customer.setUserId(createdUser.getId());
        return customerDao.create(customer);
    }

    public boolean updateCustomer(Customer customer) {
        if (customer.getId() == null) {
            throw new ValidationException("Customer id is required");
        }
        validateCustomer(customer);
        return customerDao.update(customer);
    }

    public boolean deleteCustomer(long id) {
        if (id <= 0) {
            throw new ValidationException("Customer id must be positive");
        }
        return customerDao.delete(id);
    }

    private void validateCustomer(Customer customer) {
        if (customer == null) {
            throw new ValidationException("Customer is required");
        }
        requireText(customer.getCustomerName(), "Customer name is required");
        requireText(customer.getPhone(), "Phone is required");
        requireText(customer.getEmail(), "Email is required");
        requireText(customer.getAddress(), "Address is required");
        if (!customer.getEmail().contains("@") || !customer.getEmail().contains(".")) {
            throw new ValidationException("Email format is invalid");
        }
        if (customer.getPhone().trim().length() < 7) {
            throw new ValidationException("Phone must contain at least 7 characters");
        }
    }

    private void requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ValidationException(message);
        }
    }
}