package com.cargo.management.ui;

import com.cargo.management.model.Cargo;
import com.cargo.management.model.CargoStatus;
import com.cargo.management.model.CargoType;
import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ValidationException;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class CargoPanel extends JPanel {

    private final CargoService cargoService;
    private final CustomerService customerService;
    private final PortService portService;
    private final boolean canEdit;
    private final DefaultTableModel tableModel;
    private final JTable cargoTable;

    private final JTextField searchNameField = new JTextField(15);
    private final JComboBox<CargoType> searchTypeCombo = new JComboBox<>();
    private final JComboBox<CargoStatus> searchStatusCombo = new JComboBox<>();

    public CargoPanel(CargoService cargoService, CustomerService customerService, PortService portService) {
        this(cargoService, customerService, portService, null);
    }

    public CargoPanel(CargoService cargoService, CustomerService customerService, PortService portService, User currentUser) {
        this.cargoService = cargoService;
        this.customerService = customerService;
        this.portService = portService;
        this.canEdit = currentUser == null || currentUser.getRole() == UserRole.ADMIN;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchPanel(), BorderLayout.NORTH);

        String[] columnNames = {"ID", "Name", "Type", "Weight", "Qty", "Status", "Shipment ID"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        cargoTable = new JTable(tableModel);
        cargoTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadCargo();

        add(new JScrollPane(cargoTable), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Name:"));
        searchPanel.add(searchNameField);

        searchPanel.add(new JLabel("Type:"));
        searchTypeCombo.addItem(null);
        for (CargoType type : CargoType.values()) searchTypeCombo.addItem(type);
        searchPanel.add(searchTypeCombo);

        searchPanel.add(new JLabel("Status:"));
        searchStatusCombo.addItem(null);
        for (CargoStatus status : CargoStatus.values()) searchStatusCombo.addItem(status);
        searchPanel.add(searchStatusCombo);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchCargo());
        searchPanel.add(searchButton);

        return searchPanel;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("Add Cargo");
        JButton editButton = new JButton("Edit Cargo");
        JButton deleteButton = new JButton("Delete Cargo");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);

        addButton.setEnabled(canEdit);
        editButton.setEnabled(canEdit);
        deleteButton.setEnabled(canEdit);

        addButton.addActionListener(e -> showCargoDialog(null));
        editButton.addActionListener(e -> {
            int selectedRow = cargoTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long cargoId = (Long) tableModel.getValueAt(cargoTable.convertRowIndexToModel(selectedRow), 0);
                Cargo cargo = cargoService.findCargoById(cargoId);
                showCargoDialog(cargo);
            } else {
                JOptionPane.showMessageDialog(this, "Please select cargo to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = cargoTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long cargoId = (Long) tableModel.getValueAt(cargoTable.convertRowIndexToModel(selectedRow), 0);
                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this cargo?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        cargoService.deleteCargo(cargoId);
                        loadCargo();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting cargo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select cargo to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        refreshButton.addActionListener(e -> {
            searchNameField.setText("");
            searchTypeCombo.setSelectedIndex(0);
            searchStatusCombo.setSelectedIndex(0);
            loadCargo();
        });

        return buttonPanel;
    }

    private void loadCargo() {
        try {
            List<Cargo> cargoList = cargoService.listCargo();
            updateTable(cargoList);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load cargo: " + e.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchCargo() {
        try {
            String name = searchNameField.getText();
            CargoType type = (CargoType) searchTypeCombo.getSelectedItem();
            CargoStatus status = (CargoStatus) searchStatusCombo.getSelectedItem();
            List<Cargo> cargoList = cargoService.searchCargo(name, type, status);
            updateTable(cargoList);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to search cargo: " + e.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Cargo> cargoList) {
        tableModel.setRowCount(0);
        for (Cargo cargo : cargoList) {
            tableModel.addRow(new Object[]{
                    cargo.getId(),
                    cargo.getCargoName(),
                    cargo.getCargoType(),
                    cargo.getWeight(),
                    cargo.getQuantity(),
                    cargo.getCargoStatus(),
                    cargo.getShipmentId()
            });
        }
    }

    private void showCargoDialog(Cargo cargo) {
        CargoDialog dialogPanel = new CargoDialog(cargo, customerService.listCustomers(), portService.listPorts());
        int result = JOptionPane.showConfirmDialog(this, dialogPanel, cargo == null ? "Add Cargo" : "Edit Cargo",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                Cargo cargoToSave = dialogPanel.getCargo();
                if (cargoToSave.getId() == null) {
                    cargoService.createCargo(cargoToSave);
                } else {
                    cargoService.updateCargo(cargoToSave);
                }
                searchCargo();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
                showCargoDialog(cargo);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving cargo: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}