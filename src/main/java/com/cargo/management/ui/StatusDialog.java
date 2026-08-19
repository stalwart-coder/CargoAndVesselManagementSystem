package com.cargo.management.ui;

import javax.swing.BorderFactory;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import java.awt.BorderLayout;
import java.awt.GridLayout;

public class StatusDialog<E extends Enum<E>> extends JPanel {
    private final JComboBox<E> statusCombo;
    private final JTextArea remarksArea = new JTextArea(4, 24);

    public StatusDialog(E[] statuses, E currentStatus, boolean showRemarks) {
        setLayout(new BorderLayout(0, 10));
        setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        this.statusCombo = new JComboBox<>(statuses);
        this.statusCombo.setSelectedItem(currentStatus);

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 6));
        fields.add(new javax.swing.JLabel("Status"));
        fields.add(statusCombo);
        if (showRemarks) {
            remarksArea.setLineWrap(true);
            remarksArea.setWrapStyleWord(true);
            fields.add(new javax.swing.JLabel("Remarks"));
            fields.add(remarksArea);
        }
        add(fields, BorderLayout.CENTER);
    }

    public E getStatus() {
        return statusCombo.getItemAt(statusCombo.getSelectedIndex());
    }

    public String getRemarks() {
        return remarksArea.getText().trim();
    }
}
