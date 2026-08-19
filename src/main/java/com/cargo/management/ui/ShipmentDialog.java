package com.cargo.management.ui;

import com.cargo.management.model.Cargo;
import com.cargo.management.model.Customer;
import com.cargo.management.model.Port;
import com.cargo.management.model.Shipment;
import com.cargo.management.model.Vessel;
import com.cargo.management.service.CargoService;
import com.cargo.management.service.CustomerService;
import com.cargo.management.service.PortService;
import com.cargo.management.service.VesselService;
import com.toedter.calendar.JDateChooser;

import javax.swing.*;
import java.awt.*;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Collections;
import java.util.Date;
import java.util.List;

public class ShipmentDialog extends JPanel {
    private final JComboBox<Customer> customerCombo;
    private final JComboBox<Cargo> cargoCombo = new JComboBox<>();
    private final JComboBox<Vessel> vesselCombo;
    private final JTextField sourcePortField = new JTextField(24);
    private final JTextField destPortField = new JTextField(24);
    private final JDateChooser shipmentDateChooser = new JDateChooser(new Date());
    private final JDateChooser expectedDateChooser = new JDateChooser();

    private final CargoService cargoService;
    private final PortService portService;

    public ShipmentDialog(CustomerService customerService, CargoService cargoService, VesselService vesselService, PortService portService) {
        this.cargoService = cargoService;
        this.portService = portService;

        customerCombo = new JComboBox<>(customerService.listCustomers().toArray(new Customer[0]));
        vesselCombo = new JComboBox<>(vesselService.findAvailableVessels().toArray(new Vessel[0]));

        setupRenderers();
        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        sourcePortField.setEditable(false);
        destPortField.setEditable(false);

        addRow(0, "Customer", customerCombo);
        addRow(1, "Cargo (Unassigned)", cargoCombo);
        addRow(2, "Assign to Vessel", vesselCombo);
        addRow(3, "Source Port", sourcePortField);
        addRow(4, "Destination Port", destPortField);
        addRow(5, "Shipment Date", shipmentDateChooser);
        addRow(6, "Expected Delivery", expectedDateChooser);

        customerCombo.addActionListener(e -> updateCargoList());
        cargoCombo.addActionListener(e -> updatePortFields());

        // Initial load
        updateCargoList();
    }

    private void setupRenderers() {
        customerCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Customer) setText(((Customer) value).getCustomerName());
                return this;
            }
        });
        cargoCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Cargo) setText(((Cargo) value).getCargoName());
                return this;
            }
        });
        vesselCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Vessel) setText(((Vessel) value).getVesselName());
                return this;
            }
        });
    }

    private void updateCargoList() {
        Customer selectedCustomer = (Customer) customerCombo.getSelectedItem();
        cargoCombo.removeAllItems();
        if (selectedCustomer != null) {
            List<Cargo> availableCargo = cargoService.findUnassignedCargoByCustomer(selectedCustomer.getId());
            availableCargo.forEach(cargoCombo::addItem);
        }
        updatePortFields();
    }

    private void updatePortFields() {
        Cargo selectedCargo = (Cargo) cargoCombo.getSelectedItem();
        if (selectedCargo != null) {
            sourcePortField.setText(portService.findPortById(selectedCargo.getSourcePortId()).getPortName());
            destPortField.setText(portService.findPortById(selectedCargo.getDestinationPortId()).getPortName());
        } else {
            sourcePortField.setText("");
            destPortField.setText("");
        }
    }

    public Shipment getShipment() {
        Shipment shipment = new Shipment();
        Customer customer = (Customer) customerCombo.getSelectedItem();
        Cargo cargo = (Cargo) cargoCombo.getSelectedItem();
        Vessel vessel = (Vessel) vesselCombo.getSelectedItem();

        if (customer == null || cargo == null) return null; // Or throw exception

        shipment.setCustomerId(customer.getId());
        shipment.setCargoId(cargo.getId());
        shipment.setVesselId(vessel != null ? vessel.getId() : null);
        shipment.setSourcePortId(cargo.getSourcePortId());
        shipment.setDestinationPortId(cargo.getDestinationPortId());

        if (shipmentDateChooser.getDate() != null) {
            shipment.setShipmentDate(Instant.ofEpochMilli(shipmentDateChooser.getDate().getTime()).atZone(ZoneId.systemDefault()).toLocalDate());
        }
        if (expectedDateChooser.getDate() != null) {
            shipment.setExpectedDeliveryDate(Instant.ofEpochMilli(expectedDateChooser.getDate().getTime()).atZone(ZoneId.systemDefault()).toLocalDate());
        }

        return shipment;
    }

    private void addRow(int row, String label, JComponent component) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(6, 0, 6, 12);
        add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        add(component, gbc);
    }
}