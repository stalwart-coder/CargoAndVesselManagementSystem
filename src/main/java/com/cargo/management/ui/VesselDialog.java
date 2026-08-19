package com.cargo.management.ui;

import com.cargo.management.model.Port;
import com.cargo.management.model.Vessel;
import com.cargo.management.model.VesselStatus;
import com.cargo.management.model.VesselType;

import javax.swing.*;
import java.awt.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

public class VesselDialog extends JPanel {
    private final JTextField nameField = new JTextField(24);
    private final JTextField imoField = new JTextField(24);
    private final JComboBox<VesselType> typeCombo = new JComboBox<>(VesselType.values());
    private final JTextField capacityField = new JTextField(24);
    private final JComboBox<Port> portCombo;
    private final JComboBox<VesselStatus> statusCombo = new JComboBox<>(VesselStatus.values());
    private final JTextField ownerField = new JTextField(24);
    private final Vessel vessel;

    public VesselDialog(Vessel vessel, List<Port> ports) {
        this.vessel = vessel == null ? new Vessel() : vessel;

        // Add a "null" port option for vessels not currently at a port
        portCombo = new JComboBox<>(ports.toArray(new Port[0]));
        portCombo.insertItemAt(null, 0);
        if (ports.isEmpty()) {
            portCombo.addItem(null);
        }
        portCombo.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
                super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
                if (value instanceof Port) {
                    setText(((Port) value).getPortName());
                } else {
                    setText("Not at Port");
                }
                return this;
            }
        });

        setLayout(new GridBagLayout());
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        addRow(0, "Name", nameField);
        addRow(1, "IMO Number", imoField);
        addRow(2, "Type", typeCombo);
        addRow(3, "Capacity (tons)", capacityField);
        addRow(4, "Current Port", portCombo);
        addRow(5, "Status", statusCombo);
        addRow(6, "Owner/Company", ownerField);

        nameField.setText(this.vessel.getVesselName());
        imoField.setText(this.vessel.getImoNumber());
        typeCombo.setSelectedItem(this.vessel.getVesselType());
        capacityField.setText(this.vessel.getCapacity() != null ? this.vessel.getCapacity().toPlainString() : "");
        statusCombo.setSelectedItem(this.vessel.getStatus());
        ownerField.setText(this.vessel.getOwnerCompany());

        // Select the correct port in the combo box
        Optional.ofNullable(this.vessel.getCurrentPortId())
                .flatMap(portId -> ports.stream().filter(p -> p.getId().equals(portId)).findFirst())
                .ifPresentOrElse(portCombo::setSelectedItem, () -> portCombo.setSelectedIndex(0));
    }

    public Vessel getVessel() {
        vessel.setVesselName(nameField.getText().trim());
        vessel.setImoNumber(imoField.getText().trim());
        vessel.setVesselType((VesselType) typeCombo.getSelectedItem());
        try {
            vessel.setCapacity(new BigDecimal(capacityField.getText().trim()));
        } catch (NumberFormatException e) {
            vessel.setCapacity(null); // Let service layer handle validation
        }
        Port selectedPort = (Port) portCombo.getSelectedItem();
        vessel.setCurrentPortId(selectedPort != null ? selectedPort.getId() : null);
        vessel.setStatus((VesselStatus) statusCombo.getSelectedItem());
        vessel.setOwnerCompany(ownerField.getText().trim());
        return vessel;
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