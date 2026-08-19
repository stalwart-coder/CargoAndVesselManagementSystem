package com.cargo.management.ui;

import com.cargo.management.model.Port;
import com.cargo.management.model.PortStatus;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ValidationException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class PortPanel extends JPanel {

    private final PortService portService;
    private final boolean canEdit;
    private final DefaultTableModel tableModel;
    private final JTable portTable;

    private final JTextField searchNameField = new JTextField(15);
    private final JTextField searchCountryField = new JTextField(12);
    private final JTextField searchUnLocodeField = new JTextField(10);

    public PortPanel(PortService portService) {
        this(portService, null);
    }

    public PortPanel(PortService portService, User currentUser) {
        this.portService = portService;
        this.canEdit = currentUser == null || currentUser.getRole() == UserRole.ADMIN;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchPanel(), BorderLayout.NORTH);

        String[] columnNames = {"ID", "Port Name", "City", "Country", "UN/LOCODE", "Status"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        portTable = new JTable(tableModel);
        portTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadPorts();

        add(new JScrollPane(portTable), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Name:"));
        searchPanel.add(searchNameField);
        searchPanel.add(new JLabel("Country:"));
        searchPanel.add(searchCountryField);
        searchPanel.add(new JLabel("UN/LOCODE:"));
        searchPanel.add(searchUnLocodeField);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchPorts());
        searchPanel.add(searchButton);

        return searchPanel;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("Add Port");
        JButton editButton = new JButton("Edit Port");
        JButton deleteButton = new JButton("Delete Port");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);

        addButton.setEnabled(canEdit);
        editButton.setEnabled(canEdit);
        deleteButton.setEnabled(canEdit);

        addButton.addActionListener(e -> showPortDialog(null));
        editButton.addActionListener(e -> {
            int selectedRow = portTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long portId = (Long) tableModel.getValueAt(portTable.convertRowIndexToModel(selectedRow), 0);
                Port port = portService.findPortById(portId);
                showPortDialog(port);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a port to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = portTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long portId = (Long) tableModel.getValueAt(portTable.convertRowIndexToModel(selectedRow), 0);
                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this port?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        portService.deletePort(portId);
                        loadPorts();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting port: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a port to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        refreshButton.addActionListener(e -> {
            searchNameField.setText("");
            searchCountryField.setText("");
            searchUnLocodeField.setText("");
            loadPorts();
        });

        return buttonPanel;
    }

    private void loadPorts() {
        try {
            List<Port> ports = portService.listPorts();
            updateTable(ports);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load ports: " + e.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchPorts() {
        try {
            String name = searchNameField.getText();
            String country = searchCountryField.getText();
            String unLocode = searchUnLocodeField.getText();
            List<Port> ports = portService.searchPorts(name, country, unLocode);
            updateTable(ports);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to search ports: " + e.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Port> ports) {
        tableModel.setRowCount(0);
        for (Port port : ports) {
            tableModel.addRow(new Object[]{
                    port.getId(),
                    port.getPortName(),
                    port.getCity(),
                    port.getCountry(),
                    port.getUnLocode(),
                    port.getStatus()
            });
        }
    }

    private void showPortDialog(Port port) {
        // Using JOptionPane with a custom panel for simplicity
        JTextField nameField = new JTextField(port != null ? port.getPortName() : "");
        JTextField cityField = new JTextField(port != null ? port.getCity() : "");
        JTextField countryField = new JTextField(port != null ? port.getCountry() : "");
        JTextField unLocodeField = new JTextField(port != null ? port.getUnLocode() : "");
        JComboBox<PortStatus> statusCombo = new JComboBox<>(PortStatus.values());
        if (port != null) statusCombo.setSelectedItem(port.getStatus());

        JPanel panel = new JPanel(new GridLayout(0, 2, 10, 10));
        panel.add(new JLabel("Name:"));
        panel.add(nameField);
        panel.add(new JLabel("City:"));
        panel.add(cityField);
        panel.add(new JLabel("Country:"));
        panel.add(countryField);
        panel.add(new JLabel("UN/LOCODE:"));
        panel.add(unLocodeField);
        panel.add(new JLabel("Status:"));
        panel.add(statusCombo);

        int result = JOptionPane.showConfirmDialog(this, panel, port == null ? "Add Port" : "Edit Port",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                Port portToSave = (port == null) ? new Port() : port;
                portToSave.setPortName(nameField.getText());
                portToSave.setCity(cityField.getText());
                portToSave.setCountry(countryField.getText());
                portToSave.setUnLocode(unLocodeField.getText());
                portToSave.setStatus((PortStatus) statusCombo.getSelectedItem());

                if (portToSave.getId() == null) {
                    portService.createPort(portToSave);
                } else {
                    portService.updatePort(portToSave);
                }
                searchPorts();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
                showPortDialog(port);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving port: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}