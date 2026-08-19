package com.cargo.management.ui;

import com.cargo.management.model.Shipment;
import com.cargo.management.model.ShipmentStatus;
import com.cargo.management.model.ShipmentStatusHistory;
import com.cargo.management.model.User;
import com.cargo.management.model.Vessel;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ShipmentService;
import com.cargo.management.service.ValidationException;
import com.cargo.management.service.VesselService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class ShipmentPanel extends JPanel {

    private final User currentUser;
    private final ShipmentService shipmentService;
    private final CustomerService customerService;
    private final CargoService cargoService;
    private final VesselService vesselService;
    private final PortService portService;
    private final DefaultTableModel tableModel;
    private final JTable shipmentTable;

    private final JTextField searchTrackingField = new JTextField(15);
    private final JComboBox<ShipmentStatus> searchStatusCombo = new JComboBox<>();

    public ShipmentPanel(User currentUser, ShipmentService shipmentService, CustomerService customerService, CargoService cargoService, VesselService vesselService, PortService portService) {
        this.currentUser = currentUser;
        this.shipmentService = shipmentService;
        this.customerService = customerService;
        this.cargoService = cargoService;
        this.vesselService = vesselService;
        this.portService = portService;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchPanel(), BorderLayout.NORTH);

        String[] columnNames = {"ID", "Tracking #", "Customer", "Status", "Shipment Date", "Expected Delivery"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        shipmentTable = new JTable(tableModel);
        shipmentTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadShipments();

        add(new JScrollPane(shipmentTable), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Tracking #:"));
        searchPanel.add(searchTrackingField);

        searchPanel.add(new JLabel("Status:"));
        searchStatusCombo.addItem(null);
        for (ShipmentStatus status : ShipmentStatus.values()) searchStatusCombo.addItem(status);
        searchPanel.add(searchStatusCombo);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchShipments());
        searchPanel.add(searchButton);

        return searchPanel;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("Create Shipment");
        JButton assignVesselButton = new JButton("Assign Vessel");
        JButton updateStatusButton = new JButton("Update Status");
        JButton cancelButton = new JButton("Cancel Shipment");
        JButton viewHistoryButton = new JButton("View History");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(assignVesselButton);
        buttonPanel.add(updateStatusButton);
        buttonPanel.add(cancelButton);
        buttonPanel.add(viewHistoryButton);
        buttonPanel.add(refreshButton);

        addButton.addActionListener(e -> showShipmentDialog());

        assignVesselButton.addActionListener(e -> showAssignVesselDialog());

        updateStatusButton.addActionListener(e -> showUpdateStatusDialog());

        cancelButton.addActionListener(e -> showCancelDialog());

        viewHistoryButton.addActionListener(e -> showHistoryDialog());

        refreshButton.addActionListener(e -> {
            searchTrackingField.setText("");
            searchStatusCombo.setSelectedIndex(0);
            loadShipments();
        });

        return buttonPanel;
    }

    private void loadShipments() {
        try {
            List<Shipment> shipments = shipmentService.listShipments();
            updateTable(shipments);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load shipments: " + e.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchShipments() {
        try {
            String trackingNumber = searchTrackingField.getText();
            ShipmentStatus status = (ShipmentStatus) searchStatusCombo.getSelectedItem();
            List<Shipment> shipments = shipmentService.searchShipments(trackingNumber, status);
            updateTable(shipments);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to search shipments: " + e.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Shipment> shipments) {
        tableModel.setRowCount(0);
        for (Shipment shipment : shipments) {
            String customerName = customerService.findCustomerById(shipment.getCustomerId()).getCustomerName();
            tableModel.addRow(new Object[]{
                    shipment.getId(),
                    shipment.getTrackingNumber(),
                    customerName,
                    shipment.getShipmentStatus(),
                    shipment.getShipmentDate(),
                    shipment.getExpectedDeliveryDate()
            });
        }
    }

    private void showShipmentDialog() {
        ShipmentDialog dialogPanel = new ShipmentDialog(customerService, cargoService, vesselService, portService);
        int result = JOptionPane.showConfirmDialog(this, dialogPanel, "Create New Shipment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                Shipment shipmentToCreate = dialogPanel.getShipment();
                if (shipmentToCreate == null) {
                    JOptionPane.showMessageDialog(this, "Please select a customer and cargo to create a shipment.",
                            "Missing Selection", JOptionPane.WARNING_MESSAGE);
                    return;
                }
                shipmentService.createShipment(shipmentToCreate);
                searchShipments(); // Refresh the table
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error creating shipment: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAssignVesselDialog() {
        int selectedRow = shipmentTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a shipment to assign a vessel.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long shipmentId = (Long) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 0);
        ShipmentStatus currentStatus = (ShipmentStatus) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 3);

        if (currentStatus != ShipmentStatus.PENDING && currentStatus != ShipmentStatus.APPROVED
                && currentStatus != ShipmentStatus.CARGO_RECEIVED) {
            JOptionPane.showMessageDialog(this, "Only shipments in PENDING, APPROVED, or CARGO_RECEIVED status can be assigned a vessel.",
                    "Invalid Status", JOptionPane.WARNING_MESSAGE);
            return;
        }

        List<Vessel> availableVessels = vesselService.findAvailableVessels();
        if (availableVessels.isEmpty()) {
            JOptionPane.showMessageDialog(this, "No available vessels for assignment.", "No Vessels", JOptionPane.WARNING_MESSAGE);
            return;
        }

        JComboBox<Vessel> vesselCombo = new JComboBox<>(availableVessels.toArray(new Vessel[0]));
        vesselCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Vessel) setText(((Vessel) value).getVesselName());
                return this;
            }
        });

        JPanel panel = new JPanel(new BorderLayout(0, 8));
        panel.add(new JLabel("Select Vessel:"), BorderLayout.NORTH);
        panel.add(vesselCombo, BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(this, panel, "Assign Vessel to Shipment",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            Vessel selectedVessel = (Vessel) vesselCombo.getSelectedItem();
            if (selectedVessel == null) {
                JOptionPane.showMessageDialog(this, "Please select a vessel.", "No Selection", JOptionPane.WARNING_MESSAGE);
                return;
            }
            try {
                shipmentService.assignVessel(shipmentId, selectedVessel.getId(), currentUser.getId());
                JOptionPane.showMessageDialog(this, "Vessel assigned successfully. Shipment status updated to LOADED.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                searchShipments();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error assigning vessel: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showCancelDialog() {
        int selectedRow = shipmentTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a shipment to cancel.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long shipmentId = (Long) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 0);
        ShipmentStatus currentStatus = (ShipmentStatus) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 3);

        if (currentStatus == ShipmentStatus.DELIVERED || currentStatus == ShipmentStatus.CANCELLED) {
            JOptionPane.showMessageDialog(this, "This shipment cannot be cancelled (status: " + currentStatus + ").",
                    "Invalid Status", JOptionPane.WARNING_MESSAGE);
            return;
        }

        int confirm = JOptionPane.showConfirmDialog(this,
                "Are you sure you want to cancel this shipment?", "Confirm Cancellation", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            try {
                shipmentService.cancelShipment(shipmentId, "Shipment cancelled by " + currentUser.getUsername(), currentUser.getId());
                JOptionPane.showMessageDialog(this, "Shipment cancelled successfully.", "Success", JOptionPane.INFORMATION_MESSAGE);
                searchShipments();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error cancelling shipment: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showUpdateStatusDialog() {
        int selectedRow = shipmentTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a shipment to update.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long shipmentId = (Long) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 0);
        ShipmentStatus currentStatus = (ShipmentStatus) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 3);

        StatusDialog<ShipmentStatus> dialog = new StatusDialog<>(ShipmentStatus.values(), currentStatus, true);
        int result = JOptionPane.showConfirmDialog(this, dialog, "Update Shipment Status", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                shipmentService.updateStatus(shipmentId, dialog.getStatus(), dialog.getRemarks(), currentUser.getId());
                searchShipments();
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error updating status: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showHistoryDialog() {
        int selectedRow = shipmentTable.getSelectedRow();
        if (selectedRow < 0) {
            JOptionPane.showMessageDialog(this, "Please select a shipment to view its history.", "No Selection", JOptionPane.WARNING_MESSAGE);
            return;
        }
        Long shipmentId = (Long) tableModel.getValueAt(shipmentTable.convertRowIndexToModel(selectedRow), 0);
        List<ShipmentStatusHistory> history = shipmentService.listHistory(shipmentId);

        JTextArea historyArea = new JTextArea(15, 50);
        historyArea.setEditable(false);
        StringBuilder historyText = new StringBuilder("Shipment History:\n\n");
        for (ShipmentStatusHistory item : history) {
            historyText.append(String.format("%s - %s\n", item.getChangedAt(), item.getStatus()));
            if (item.getRemarks() != null && !item.getRemarks().isBlank()) {
                historyText.append(String.format("  Remarks: %s\n", item.getRemarks()));
            }
            historyText.append("\n");
        }
        historyArea.setText(historyText.toString());
        JOptionPane.showMessageDialog(this, new JScrollPane(historyArea), "Shipment Status History", JOptionPane.INFORMATION_MESSAGE);
    }
}