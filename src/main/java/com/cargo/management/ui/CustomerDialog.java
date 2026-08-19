package com.cargo.management.ui;

import com.cargo.management.model.Customer;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.service.PasswordService;
import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class CustomerDialog extends JPanel {
    private final JTextField nameField = new JTextField(24);
    private final JTextField companyField = new JTextField(24);
    private final JTextField phoneField = new JTextField(24);
    private final JTextField emailField = new JTextField(24);
    private final JPasswordField passwordField = new JPasswordField(24);
    private final JPasswordField confirmPasswordField = new JPasswordField(24);
    private final JTextField userField = new JTextField(24); // username for login
    private final javax.swing.JTextArea addressArea = new javax.swing.JTextArea(4, 24);
    private final Customer customer;
    private final PasswordService passwordService;

    public CustomerDialog(Customer customer) {
        this(customer, new PasswordService());
    }

    public CustomerDialog(Customer customer, PasswordService passwordService) {
        this.customer = customer == null ? new Customer() : customer;
        this.passwordService = passwordService;
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        addRow(0, "Name", nameField);
        addRow(1, "Company", companyField);
        addRow(2, "Phone", phoneField);
        addRow(3, "Email", emailField);
        addRow(4, "Password", passwordField);
        addRow(5, "Confirm Password", confirmPasswordField);
        addRow(6, "Username (login)", userField);
        addressArea.setLineWrap(true);
        addressArea.setWrapStyleWord(true);
        addRow(7, "Address", addressArea);

        nameField.setText(this.customer.getCustomerName());
        companyField.setText(this.customer.getCompanyName());
        phoneField.setText(this.customer.getPhone());
        emailField.setText(this.customer.getEmail());
        if (this.customer.getId() != null) { // Edit mode - hide auth fields
            passwordField.setVisible(false);
            confirmPasswordField.setVisible(false);
            userField.setVisible(false);
        }
    }

    public Customer getCustomer() {
        customer.setCustomerName(nameField.getText().trim());
        customer.setCompanyName(companyField.getText().trim());
        customer.setPhone(phoneField.getText().trim());
        customer.setEmail(emailField.getText().trim());
        customer.setAddress(addressArea.getText().trim());
        return customer;
    }

    public User getUser() {
        User user = new User();
        user.setUsername(userField.getText().trim());
        user.setPasswordHash(passwordService.hashPassword(String.valueOf(passwordField.getPassword())));
        user.setRole(UserRole.CUSTOMER);
        user.setActive(true);
        return user;
    }

    public boolean validatePasswords() {
        String pw = String.valueOf(passwordField.getPassword());
        String confirm = String.valueOf(confirmPasswordField.getPassword());
        return pw.equals(confirm) && !pw.isBlank();
    }

    private void addRow(int row, String label, JComponent component) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(6, 0, 6, 12);
        add(new javax.swing.JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        add(component, gbc);
    }
}
