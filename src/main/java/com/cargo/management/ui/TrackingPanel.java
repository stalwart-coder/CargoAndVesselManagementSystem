package com.cargo.management.ui;

import com.cargo.management.model.Cargo;
import com.cargo.management.model.Customer;
import com.cargo.management.model.Port;
import com.cargo.management.model.Shipment;
import com.cargo.management.model.ShipmentStatusHistory;
import com.cargo.management.model.Vessel;
import com.cargo.management.service.BarcodeService;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.ShipmentService;
import com.cargo.management.service.ValidationException;
import com.cargo.management.service.VesselService;

import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTabbedPane;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.Path;
import java.util.List;

public class TrackingPanel extends JPanel {

    private final ShipmentService shipmentService;
    private final CustomerService customerService;
    private final CargoService cargoService;
    private final VesselService vesselService;
    private final PortService portService;
    private final BarcodeService barcodeService;

    private final JTextField trackingField = new JTextField(20);
    private final JPanel detailsPanel = new JPanel(new GridBagLayout());
    private final JTable historyTable;
    private final DefaultTableModel historyModel;
    private Shipment currentShipment;

    public TrackingPanel(ShipmentService shipmentService, CustomerService customerService,
                         CargoService cargoService, VesselService vesselService, PortService portService) {
        this.shipmentService = shipmentService;
        this.customerService = customerService;
        this.cargoService = cargoService;
        this.vesselService = vesselService;
        this.portService = portService;
        this.barcodeService = new BarcodeService();

        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        add(buildSearchPanel(), BorderLayout.NORTH);

        JPanel centerPanel = new JPanel(new BorderLayout(10, 10));
        centerPanel.add(buildDetailsPanel(), BorderLayout.NORTH);

        String[] columnNames = {"Date/Time", "Status", "Remarks"};
        historyModel = new DefaultTableModel(columnNames, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        historyTable = new JTable(historyModel);
        historyTable.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        centerPanel.add(new JScrollPane(historyTable), BorderLayout.CENTER);

        add(centerPanel, BorderLayout.CENTER);
    }

    private JPanel buildSearchPanel() {
        JPanel searchPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        searchPanel.add(new JLabel("Tracking Number:"));
        searchPanel.add(trackingField);

        JButton trackButton = new JButton("Track Shipment");
        trackButton.addActionListener(e -> trackShipment());
        searchPanel.add(trackButton);

        JButton generateBarcodeButton = new JButton("QR / Barcode");
        generateBarcodeButton.addActionListener(e -> generateCodes());
        searchPanel.add(generateBarcodeButton);

        trackingField.addActionListener(e -> trackShipment());

        return searchPanel;
    }

    private JPanel buildDetailsPanel() {
        detailsPanel.setBorder(BorderFactory.createTitledBorder("Shipment Details"));
        return detailsPanel;
    }

    private void trackShipment() {
        String trackingNumber = trackingField.getText().trim();
        if (trackingNumber.isBlank()) {
            JOptionPane.showMessageDialog(this, "Please enter a tracking number.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return;
        }

        try {
            currentShipment = shipmentService.findShipmentByTrackingNumber(trackingNumber);
            displayShipmentDetails(currentShipment);
            displayHistory(currentShipment.getId());
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Not Found", JOptionPane.WARNING_MESSAGE);
            clearDetails();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Error tracking shipment: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void generateCodes() {
        if (currentShipment == null) {
            JOptionPane.showMessageDialog(this, "Please track a shipment first to generate its QR/barcode.",
                    "No Shipment", JOptionPane.WARNING_MESSAGE);
            return;
        }

        String tracking = currentShipment.getTrackingNumber();
        try {
            ImageIcon qrIcon = barcodeService.generateQrCodeIcon(tracking);
            ImageIcon barcodeIcon = barcodeService.generateBarcodeIcon(tracking);

            JPanel panel = new JPanel(new BorderLayout(10, 10));
            JTabbedPane tabs = new JTabbedPane();
            tabs.addTab("QR Code", new JLabel(qrIcon));
            tabs.addTab("Barcode", new JLabel(barcodeIcon));

            JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
            JButton saveButton = new JButton("Save QR Code");
            buttonPanel.add(saveButton);
            panel.add(tabs, BorderLayout.CENTER);
            panel.add(buttonPanel, BorderLayout.SOUTH);

            saveButton.addActionListener(e -> {
                try {
                    Path savedPath = barcodeService.saveQrCodeToFile(tracking, null);
                    JOptionPane.showMessageDialog(this,
                            "QR code saved to:\n" + savedPath.toAbsolutePath(),
                            "Saved", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "Failed to save QR code: " + ex.getMessage(),
                            "Error", JOptionPane.ERROR_MESSAGE);
                }
            });

            JOptionPane.showMessageDialog(this, panel, "Tracking Code - " + tracking,
                    JOptionPane.PLAIN_MESSAGE);
        } catch (RuntimeException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Generation Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void displayShipmentDetails(Shipment shipment) {
        detailsPanel.removeAll();
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(4, 8, 4, 16);

        Customer customer = customerService.findCustomerById(shipment.getCustomerId());
        Cargo cargo = cargoService.findCargoById(shipment.getCargoId());
        Port sourcePort = portService.findPortById(shipment.getSourcePortId());
        Port destPort = portService.findPortById(shipment.getDestinationPortId());
        String vesselName = shipment.getVesselId() != null
                ? vesselService.findVesselById(shipment.getVesselId()).getVesselName()
                : "Not Assigned";

        addDetailRow(gbc, "Shipment ID:", String.valueOf(shipment.getId()));
        addDetailRow(gbc, "Tracking Number:", shipment.getTrackingNumber());
        addDetailRow(gbc, "Customer:", customer.getCustomerName());
        addDetailRow(gbc, "Cargo:", cargo.getCargoName());
        addDetailRow(gbc, "Vessel:", vesselName);
        addDetailRow(gbc, "Source Port:", sourcePort.getPortName());
        addDetailRow(gbc, "Destination Port:", destPort.getPortName());
        addDetailRow(gbc, "Shipment Date:", String.valueOf(shipment.getShipmentDate()));
        addDetailRow(gbc, "Expected Delivery:", String.valueOf(shipment.getExpectedDeliveryDate()));
        addDetailRow(gbc, "Current Status:", String.valueOf(shipment.getShipmentStatus()));

        detailsPanel.revalidate();
        detailsPanel.repaint();
    }

    private void addDetailRow(GridBagConstraints gbc, String label, String value) {
        gbc.gridx = 0;
        gbc.weightx = 0;
        detailsPanel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        JLabel valueLabel = new JLabel(value);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD));
        detailsPanel.add(valueLabel, gbc);

        gbc.gridy++;
    }

    private void displayHistory(long shipmentId) {
        historyModel.setRowCount(0);
        List<ShipmentStatusHistory> history = shipmentService.listHistory(shipmentId);
        for (ShipmentStatusHistory item : history) {
            historyModel.addRow(new Object[]{
                    item.getChangedAt(),
                    item.getStatus(),
                    item.getRemarks() != null ? item.getRemarks() : ""
            });
        }
    }

    private void clearDetails() {
        detailsPanel.removeAll();
        detailsPanel.revalidate();
        detailsPanel.repaint();
        historyModel.setRowCount(0);
        currentShipment = null;
    }
}