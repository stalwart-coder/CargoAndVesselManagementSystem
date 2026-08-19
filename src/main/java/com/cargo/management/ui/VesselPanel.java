package com.cargo.management.ui;

import com.cargo.management.model.User;
import com.cargo.management.model.UserRole;
import com.cargo.management.model.Vessel;
import com.cargo.management.model.VesselStatus;
import com.cargo.management.model.VesselType;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ValidationException;
import com.cargo.management.service.VesselService;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;

public class VesselPanel extends JPanel {

    private final VesselService vesselService;
    private final PortService portService;
    private final boolean canEdit;
    private final DefaultTableModel tableModel;
    private final JTable vesselTable;

    private final JTextField searchNameField = new JTextField(15);
    private final JTextField searchImoField = new JTextField(12);
    private final JComboBox<VesselType> searchTypeCombo = new JComboBox<>();
    private final JComboBox<VesselStatus> searchStatusCombo = new JComboBox<>();

    public VesselPanel(VesselService vesselService, PortService portService) {
        this(vesselService, portService, null);
    }

    public VesselPanel(VesselService vesselService, PortService portService, User currentUser) {
        this.vesselService = vesselService;
        this.portService = portService;
        this.canEdit = currentUser == null || currentUser.getRole() == UserRole.ADMIN;

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // Search Panel
        add(buildSearchPanel(), BorderLayout.NORTH);

        // Table setup
        String[] columnNames = {"ID", "Vessel Name", "IMO", "Type", "Status", "Capacity", "Owner"};
        tableModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        vesselTable = new JTable(tableModel);
        vesselTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        loadVessels();

        add(new JScrollPane(vesselTable), BorderLayout.CENTER);

        // Button panel
        add(buildButtonPanel(), BorderLayout.SOUTH);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Name:"));
        searchPanel.add(searchNameField);
        searchPanel.add(new JLabel("IMO:"));
        searchPanel.add(searchImoField);

        searchPanel.add(new JLabel("Type:"));
        searchTypeCombo.addItem(null); // For "All" option
        for (VesselType type : VesselType.values()) {
            searchTypeCombo.addItem(type);
        }
        searchPanel.add(searchTypeCombo);

        searchPanel.add(new JLabel("Status:"));
        searchStatusCombo.addItem(null); // For "All" option
        for (VesselStatus status : VesselStatus.values()) {
            searchStatusCombo.addItem(status);
        }
        searchPanel.add(searchStatusCombo);

        JButton searchButton = new JButton("Search");
        searchButton.addActionListener(e -> searchVessels());
        searchPanel.add(searchButton);

        return searchPanel;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton addButton = new JButton("Add Vessel");
        JButton editButton = new JButton("Edit Vessel");
        JButton deleteButton = new JButton("Delete Vessel");
        JButton refreshButton = new JButton("Refresh");

        buttonPanel.add(addButton);
        buttonPanel.add(editButton);
        buttonPanel.add(deleteButton);
        buttonPanel.add(refreshButton);

        addButton.setEnabled(canEdit);
        editButton.setEnabled(canEdit);
        deleteButton.setEnabled(canEdit);

        addButton.addActionListener(e -> showVesselDialog(null));
        editButton.addActionListener(e -> {
            int selectedRow = vesselTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long vesselId = (Long) tableModel.getValueAt(vesselTable.convertRowIndexToModel(selectedRow), 0);
                Vessel vessel = vesselService.findVesselById(vesselId);
                showVesselDialog(vessel);
            } else {
                JOptionPane.showMessageDialog(this, "Please select a vessel to edit.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        deleteButton.addActionListener(e -> {
            int selectedRow = vesselTable.getSelectedRow();
            if (selectedRow >= 0) {
                Long vesselId = (Long) tableModel.getValueAt(vesselTable.convertRowIndexToModel(selectedRow), 0);
                int confirm = JOptionPane.showConfirmDialog(this, "Are you sure you want to delete this vessel?", "Confirm Deletion", JOptionPane.YES_NO_OPTION);
                if (confirm == JOptionPane.YES_OPTION) {
                    try {
                        vesselService.deleteVessel(vesselId);
                        loadVessels();
                    } catch (Exception ex) {
                        JOptionPane.showMessageDialog(this, "Error deleting vessel: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    }
                }
            } else {
                JOptionPane.showMessageDialog(this, "Please select a vessel to delete.", "No Selection", JOptionPane.WARNING_MESSAGE);
            }
        });

        refreshButton.addActionListener(e -> {
            searchNameField.setText("");
            searchImoField.setText("");
            searchTypeCombo.setSelectedIndex(0);
            searchStatusCombo.setSelectedIndex(0);
            loadVessels();
        });

        return buttonPanel;
    }

    private void loadVessels() {
        try {
            List<Vessel> vessels = vesselService.listVessels();
            updateTable(vessels);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load vessels: " + e.getMessage(), "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void searchVessels() {
        try {
            String name = searchNameField.getText();
            String imo = searchImoField.getText();
            VesselType type = (VesselType) searchTypeCombo.getSelectedItem();
            VesselStatus status = (VesselStatus) searchStatusCombo.getSelectedItem();
            List<Vessel> vessels = vesselService.searchVessels(name, imo, type, status);
            updateTable(vessels);
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to search vessels: " + e.getMessage(), "Search Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void updateTable(List<Vessel> vessels) {
        tableModel.setRowCount(0); // Clear existing data
        for (Vessel vessel : vessels) {
            tableModel.addRow(new Object[]{
                    vessel.getId(),
                    vessel.getVesselName(),
                    vessel.getImoNumber(),
                    vessel.getVesselType(),
                    vessel.getStatus(),
                    vessel.getCapacity(),
                    vessel.getOwnerCompany()
            });
        }
    }

    private void showVesselDialog(Vessel vessel) {
        VesselDialog dialogPanel = new VesselDialog(vessel, portService.listPorts());
        int result = JOptionPane.showConfirmDialog(this, dialogPanel, vessel == null ? "Add Vessel" : "Edit Vessel",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            try {
                Vessel vesselToSave = dialogPanel.getVessel();
                if (vesselToSave.getId() == null) {
                    vesselService.createVessel(vesselToSave);
                } else {
                    vesselService.updateVessel(vesselToSave);
                }
                searchVessels(); // Refresh table with current search filters
            } catch (ValidationException | IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation Error", JOptionPane.ERROR_MESSAGE);
                showVesselDialog(vessel); // Re-show dialog with invalid data
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "Error saving vessel: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}