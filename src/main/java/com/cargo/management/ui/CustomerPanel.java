package com.cargo.management.ui;

import com.cargo.management.model.Customer;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.ValidationException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CustomerPanel extends JPanel {

    private final CustomerService customerService;
    private final boolean canEdit;
    private final DefaultTableModel tableModel;
    private final JTable customerTable;

    private final JTextField searchNameField = new JTextField(15);
    private final JTextField searchCompanyField = new JTextField(12);
    private final JTextField searchEmailField = new JTextField(15);

    public CustomerPanel(CustomerService customerService) {
        this(customerService, null);
    }

    public CustomerPanel(CustomerService customerService, User currentUser) {
        this.customerService = customerService;
        this.canEdit = currentUser == null || currentUser.getRole() == UserRole.ADMIN;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchPanel(), BorderLayout.NORTH);

        String[] columnNames = {"ID", "Name", "Company", "Phone", "Email"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        customerTable = new JTable(tableModel);
        customerTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadCustomers();

        add(new JScrollPane(customerTable), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Name:"));
        searchPanel.add(searchNameField);
        searchPanel.add(new JLabel("Company:"));
        searchPanel.add(searchCompanyField);
        searchPanel.add(new JLabel("Email:"));
        searchPanel.add(searchEmailField);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchCustomers());
        searchPanel.add(searchButton);

        return searchPanel;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("Add Customer");
        JButton editButton = new JButton("Edit Customer");
        JButton deleteButton = new JButton("Delete Customer");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);

        addButton.setEnabled(canEdit);
        editButton.setEnabled(canEdit);
        deleteButton.setEnabled(canEdit);

        addButton.addActionListener(e -> showCustomerDialog(null));
        editButton.addActionListener(e -> {
            int selectedRow = customerTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long customerId = (Long) tableModel.getValueAt(customerTable.convertRowIndexToModel(selectedRow), 0);
                Customer customer = customerService.findCustomerById(customerId);
                showCustomerDialog(customer);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a customer to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = customerTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long customerId = (Long) tableModel.getValueAt(customerTable.convertRowIndexToModel(selectedRow), 0);
                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this customer?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        customerService.deleteCustomer(customerId);
                        loadCustomers();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting customer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a customer to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        refreshButton.addActionListener(e -> {
            searchNameField.setText("");
            searchCompanyField.setText("");
            searchEmailField.setText("");
            loadCustomers();
        });

        return buttonPanel;
    }

    private void loadCustomers() {
        try {
            List<Customer> customers = customerService.listCustomers();
            updateTable(customers);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load customers: " + e.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchCustomers() {
        try {
            String name = searchNameField.getText();
            String company = searchCompanyField.getText();
            String email = searchEmailField.getText();
            List<Customer> customers = customerService.listCustomers().stream()
                    .filter(c -> name.isBlank() || c.getCustomerName().toLowerCase().contains(name.toLowerCase()))
                    .filter(c -> company.isBlank() || (c.getCompanyName() != null && c.getCompanyName().toLowerCase().contains(company.toLowerCase())))
                    .filter(c -> email.isBlank() || c.getEmail().toLowerCase().contains(email.toLowerCase()))
                    .toList();
            updateTable(customers);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to search customers: " + e.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Customer> customers) {
        tableModel.setRowCount(0);
        for (Customer customer : customers) {
            tableModel.addRow(new Object[]{
                    customer.getId(),
                    customer.getCustomerName(),
                    customer.getCompanyName(),
                    customer.getPhone(),
                    customer.getEmail()
            });
        }
    }

    private void showCustomerDialog(Customer customer) {
        CustomerDialog dialogPanel = new CustomerDialog(customer);
        int result = JOptionPane.showConfirmDialog(this, dialogPanel, customer == null ? "Add Customer" : "Edit Customer",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                Customer customerToSave = dialogPanel.getCustomer();
                if (customerToSave.getId() == null) {
                    customerService.createCustomer(customerToSave);
                } else {
                    customerService.updateCustomer(customerToSave);
                }
                searchCustomers();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
                showCustomerDialog(customer);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving customer: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}