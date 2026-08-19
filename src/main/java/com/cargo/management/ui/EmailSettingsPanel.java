package com.cargo.management.ui;

import com.cargo.management.dao.EmailSettingDao;
import com.cargo.management.model.EmailSetting;
import com.cargo.management.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;

public class EmailSettingsPanel extends JPanel {
    private final EmailSettingDao emailSettingDao;

    private final JTextField smtpHostField = new JTextField(20);
    private final JTextField smtpPortField = new JTextField(8);
    private final JTextField usernameField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JTextField fromAddressField = new JTextField(20);
    private final JTextField fromNameField = new JTextField(20);
    private final JCheckBox useTlsCheck = new JCheckBox("Use TLS");
    private final JCheckBox statusEnabledCheck = new JCheckBox("Enable shipment status emails");

    public EmailSettingsPanel() {
        this(new EmailSettingDao());
    }

    public EmailSettingsPanel(EmailSettingDao emailSettingDao) {
        this.emailSettingDao = emailSettingDao;
        setLayout(new BorderLayout(10, 10));
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        add(buildForm(), BorderLayout.CENTER);
        add(buildButtonPanel(), BorderLayout.SOUTH);

        loadSettings();
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(4, 0, 4, 12);

        addField(form, gbc, "SMTP Host:", smtpHostField);
        addField(form, gbc, "SMTP Port:", smtpPortField);
        addField(form, gbc, "Username:", usernameField);
        addField(form, gbc, "Password:", passwordField);
        addField(form, gbc, "From Address:", fromAddressField);
        addField(form, gbc, "From Name:", fromNameField);

        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(8, 0, 4, 0);
        form.add(useTlsCheck, gbc);

        gbc.gridy++;
        form.add(statusEnabledCheck, gbc);

        return form;
    }

    private void addField(JPanel panel, GridBagConstraints gbc, String label, JTextField field) {
        gbc.gridx = 0;
        gbc.gridwidth = 1;
        panel.add(new JLabel(label), gbc);

        gbc.gridx = 1;
        field.setPreferredSize(new Dimension(220, 30));
        panel.add(field, gbc);

        gbc.gridy++;
    }

    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton saveButton = new JButton("Save Settings");
        JButton testButton = new JButton("Test Connection");

        buttonPanel.add(testButton);
        buttonPanel.add(saveButton);

        saveButton.addActionListener(e -> saveSettings());
        testButton.addActionListener(e -> testConnection());

        return buttonPanel;
    }

    private void loadSettings() {
        try {
            Optional<EmailSetting> settings = emailSettingDao.findFirst();
            if (settings.isPresent()) {
                EmailSetting setting = settings.get();
                smtpHostField.setText(setting.getSmtpHost());
                smtpPortField.setText(String.valueOf(setting.getSmtpPort()));
                usernameField.setText(setting.getUsername() != null ? setting.getUsername() : "");
                passwordField.setText(setting.getPassword() != null ? setting.getPassword() : "");
                fromAddressField.setText(setting.getFromAddress());
                fromNameField.setText(setting.getFromName());
                useTlsCheck.setSelected(setting.isUseTls());
                statusEnabledCheck.setSelected(setting.isShipmentStatusEnabled());
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "Failed to load email settings: " + e.getMessage(),
                    "Load Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveSettings() {
        try {
            Optional<EmailSetting> existing = emailSettingDao.findFirst();
            EmailSetting setting = existing.orElseGet(() -> {
                EmailSetting s = new EmailSetting();
                s.setId(1L);
                return s;
            });

            setting.setSmtpHost(smtpHostField.getText().trim());
            setting.setSmtpPort(Integer.parseInt(smtpPortField.getText().trim()));
            setting.setUsername(usernameField.getText().trim().isEmpty() ? null : usernameField.getText().trim());
            setting.setPassword(new String(passwordField.getPassword()).isEmpty() ? null : new String(passwordField.getPassword()));
            setting.setFromAddress(fromAddressField.getText().trim());
            setting.setFromName(fromNameField.getText().trim());
            setting.setUseTls(useTlsCheck.isSelected());
            setting.setShipmentStatusEnabled(statusEnabledCheck.isSelected());

            if (setting.getSmtpHost().isEmpty() || setting.getSmtpPort() <= 0 || setting.getFromAddress().isEmpty()) {
                throw new ValidationException("SMTP Host, Port, and From Address are required");
            }

            boolean saved = emailSettingDao.update(setting);
            if (saved) {
                JOptionPane.showMessageDialog(this, "Email settings saved successfully.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
            } else {
                JOptionPane.showMessageDialog(this, "Failed to save email settings.",
                        "Error", JOptionPane.ERROR_MESSAGE);
            }
        } catch (NumberFormatException ex) {
            JOptionPane.showMessageDialog(this, "SMTP Port must be a number.", "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to save settings: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void testConnection() {
        JOptionPane.showMessageDialog(this,
                "Email testing requires sending actual emails.\n" +
                        "To test, configure your SMTP settings and save them.\n" +
                        "Shipment status changes will trigger test emails automatically.",
                "Test Email", JOptionPane.INFORMATION_MESSAGE);
    }
}