package com.cargo.management.ui;

import com.cargo.management.model.Cargo;
import com.cargo.management.model.CargoStatus;
import com.cargo.management.model.CargoType;
import com.cargo.management.model.Customer;
import com.cargo.management.model.Port;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class CargoDialog extends JPanel {
    private final JTextField nameField = new JTextField(24);
    private final JComboBox<CargoType> typeCombo = new JComboBox<>(CargoType.values());
    private final JTextArea descriptionArea = new JTextArea(3, 24);
    private final JTextField weightField = new JTextField(24);
    private final JTextField quantityField = new JTextField(24);
    private final JComboBox<Port> sourcePortCombo;
    private final JComboBox<Port> destPortCombo;
    private final JComboBox<Customer> customerCombo;
    private final JComboBox<CargoStatus> statusCombo = new JComboBox<>(CargoStatus.values());
    private final Cargo cargo;

    public CargoDialog(Cargo cargo, List<Customer> customers, List<Port> ports) {
        this.cargo = cargo == null ? new Cargo() : cargo;

        customerCombo = new JComboBox<>(customers.toArray(new Customer[0]));
        sourcePortCombo = new JComboBox<>(ports.toArray(new Port[0]));
        destPortCombo = new JComboBox<>(ports.toArray(new Port[0]));

        if (customers.isEmpty()) {
            customerCombo.addItem(null);
        }
        if (ports.isEmpty()) {
            sourcePortCombo.addItem(null);
            destPortCombo.addItem(null);
        }

        customerCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Customer) setText(((Customer) value).getCustomerName());
                return this;
            }
        });

        DefaultListCellRenderer portRenderer = new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Port) setText(((Port) value).getPortName());
                return this;
            }
        };
        sourcePortCombo.setRenderer(portRenderer);
        destPortCombo.setRenderer(portRenderer);

        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        addRow(0, "Name", nameField);
        addRow(1, "Type", typeCombo);
        addRow(2, "Description", new JScrollPane(descriptionArea));
        addRow(3, "Weight (kg)", weightField);
        addRow(4, "Quantity", quantityField);
        addRow(5, "Customer", customerCombo);
        addRow(6, "Source Port", sourcePortCombo);
        addRow(7, "Destination Port", destPortCombo);
        addRow(8, "Status", statusCombo);

        nameField.setText(this.cargo.getCargoName());
        typeCombo.setSelectedItem(this.cargo.getCargoType());
        descriptionArea.setText(this.cargo.getDescription());
        weightField.setText(this.cargo.getWeight() != null ? this.cargo.getWeight().toPlainString() : "");
        quantityField.setText(String.valueOf(this.cargo.getQuantity()));
        statusCombo.setSelectedItem(this.cargo.getCargoStatus() != null ? this.cargo.getCargoStatus() : CargoStatus.REGISTERED);

        Optional.ofNullable(this.cargo.getCustomerId()).flatMap(id -> customers.stream().filter(c -> c.getId().equals(id)).findFirst()).ifPresent(customerCombo::setSelectedItem);
        Optional.ofNullable(this.cargo.getSourcePortId()).flatMap(id -> ports.stream().filter(p -> p.getId().equals(id)).findFirst()).ifPresent(sourcePortCombo::setSelectedItem);
        Optional.ofNullable(this.cargo.getDestinationPortId()).flatMap(id -> ports.stream().filter(p -> p.getId().equals(id)).findFirst()).ifPresent(destPortCombo::setSelectedItem);
    }

    public Cargo getCargo() {
        cargo.setCargoName(nameField.getText().trim());
        cargo.setCargoType((CargoType) typeCombo.getSelectedItem());
        cargo.setDescription(descriptionArea.getText().trim());
        try {
            cargo.setWeight(new BigDecimal(weightField.getText().trim()));
        } catch (NumberFormatException e) {
            cargo.setWeight(null);
        }
        try {
            cargo.setQuantity(Integer.parseInt(quantityField.getText().trim()));
        } catch (NumberFormatException e) {
            cargo.setQuantity(0);
        }
        Customer selectedCustomer = (Customer) customerCombo.getSelectedItem();
        Port selectedSource = (Port) sourcePortCombo.getSelectedItem();
        Port selectedDest = (Port) destPortCombo.getSelectedItem();
        cargo.setCustomerId(selectedCustomer != null ? selectedCustomer.getId() : null);
        cargo.setSourcePortId(selectedSource != null ? selectedSource.getId() : null);
        cargo.setDestinationPortId(selectedDest != null ? selectedDest.getId() : null);
        cargo.setCargoStatus((CargoStatus) statusCombo.getSelectedItem());
        return cargo;
    }

    private void addRow(int row, String label, JComponent component) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row;
        gbc.anchor = GridBagConstraints.NORTHWEST;
        gbc.insets = new Insets(6, 0, 6, 12);
        add(new JLabel(label), gbc);

        gbc.gridx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        add(component, gbc);
    }
}