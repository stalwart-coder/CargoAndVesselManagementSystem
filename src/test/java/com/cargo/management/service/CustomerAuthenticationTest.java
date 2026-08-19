package com.cargo.management.service;

import com.cargo.management.dao.CustomerDao;
import com.cargo.management.dao.UserDao;
import com.cargo.management.model.Customer;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Test for customer creation and authentication flow.
 * Verifies that creating a customer creates both a user account and a customer profile,
 * and that login works with the same credentials.
 */
class CustomerAuthenticationTest {

    private CustomerService customerService;
    private UserDao userDao;
    private CustomerDao customerDao;

    @BeforeEach
    void setUp() {
        // Initialize fresh DAOs for each test (creates new in-memory database each time)
        userDao = new UserDao();
        customerDao = new CustomerDao();
        customerService = new CustomerService(new CustomerDao(), userDao, new PasswordService());
    }

    @AfterEach
    void tearDown() {
        // Clean up
    }

    @Test
    void testCreateCustomer_and_Authenticate() {
        // Test: Create customer with unique email, then authenticate
        // Expected: authentication succeeds and returns CUSTOMER user
        
        // First, create a customer with a unique email
        Customer customer = new Customer();
        customer.setCustomerName("Rahul");
        customer.setCompanyName("Test Company");
        customer.setPhone("+919810001111");
        customer.setEmail("unique1@example.com");
        customer.setAddress("Test Address");
        
        // This should create both a User and a Customer record
        Customer created = customerService.createCustomer(customer);
        
        // Verify customer was created with userId linked
        assertNotNull(created.getId(), "Customer should have an id");
        assertNotNull(created.getUserId(), "Customer should have a userId linked to users table");
        
        // Verify we can find the user by username (email used as username)
        Optional<User> userOpt = userDao.findByUsername("unique1@example.com");
        assertTrue(userOpt.isPresent(), "User should be created in users table");
        User user = userOpt.get();
        
        // Verify user details
        assertEquals("unique1@example.com", user.getUsername(), "Username should be the email");
        assertEquals(UserRole.CUSTOMER, user.getRole(), "Role should be CUSTOMER");
        assertTrue(user.isActive(), "User should be active");
        
        // Verify password is hashed (not plain text)
        assertNotNull(user.getPasswordHash(), "Password hash should not be null");
        assertFalse(user.getPasswordHash().isBlank(), "Password hash should not be empty");
        
        // Test authentication with correct password
        Optional<User> loggedInUser = authServiceLogin("unique1@example.com", "Rahul@123");
        assertTrue(loggedInUser.isPresent(), "Login with correct password should succeed");
        User loggedIn = loggedInUser.get();
        assertEquals(UserRole.CUSTOMER, loggedIn.getRole(), "Logged in user should have CUSTOMER role");
        assertTrue(loggedIn.isActive(), "Logged in user should be active");
        
        // Test authentication with wrong password
        Optional<User> wrongLogin = authServiceLogin("unique1@example.com", "wrongpassword");
        assertFalse(wrongLogin.isPresent(), "Login with wrong password should fail");
    }

    @Test
    void testCreateCustomer_withWrongPassword_failsLogin() {
        // Test: Create customer, then try login with wrong password
        // Expected: authentication fails
        
        // Use a different unique email for this test
        Customer customer = new Customer();
        customer.setCustomerName("TestUser");
        customer.setCompanyName("Company");
        customer.setPhone("+919810001112");
        customer.setEmail("unique2@example.com");
        customer.setAddress("Test Address");
        
        customerService.createCustomer(customer);
        
        // Try login with wrong password
        Optional<User> login = authServiceLogin("unique2@example.com", "wrongpassword123");
        assertFalse(login.isPresent(), "Login with wrong password should fail");
    }

    // Helper method to login via authentication service
    private Optional<User> authServiceLogin(String username, String password) {
        return new AuthenticationService(userDao, new PasswordService()).login(username, password);
    }
}