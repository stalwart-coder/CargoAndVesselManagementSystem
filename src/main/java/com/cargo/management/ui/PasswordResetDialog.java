package com.cargo.management.ui;

import com.cargo.management.service.PasswordResetService;
import com.cargo.management.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

public class PasswordResetDialog extends JPanel {
    private final PasswordResetService resetService;
    private final JTextField usernameField = new JTextField(22);
    private final JTextField tokenField = new JTextField(22);
    private final JPasswordField newPasswordField = new JPasswordField(22);
    private final JPasswordField confirmPasswordField = new JPasswordField(22);

    public PasswordResetDialog(PasswordResetService resetService) {
        this.resetService = resetService;
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        add(buildForm(), BorderLayout.CENTER);
    }

    private JPanel buildForm() {
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(4, 0, 4, 12);

        form.add(new JLabel("Username:"), gbc);
        gbc.gridx = 1;
        usernameField.setPreferredSize(new Dimension(260, 30));
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        form.add(new JLabel("Reset Token:"), gbc);
        gbc.gridx = 1;
        tokenField.setPreferredSize(new Dimension(260, 30));
        form.add(tokenField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        form.add(new JLabel("New Password:"), gbc);
        gbc.gridx = 1;
        newPasswordField.setPreferredSize(new Dimension(260, 30));
        form.add(newPasswordField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        form.add(new JLabel("Confirm Password:"), gbc);
        gbc.gridx = 1;
        confirmPasswordField.setPreferredSize(new Dimension(260, 30));
        form.add(confirmPasswordField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.insets = new Insets(14, 0, 0, 0);
        form.add(new JLabel("<html><i>Enter your username to request a reset token (or check your email).<br/>" +
                "The token is valid for 30 minutes.</i></html>"), gbc);

        return form;
    }

    public void requestToken() {
        try {
            String username = usernameField.getText().trim();
            if (username.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Please enter your username.", "Input Required", JOptionPane.WARNING_MESSAGE);
                return;
            }
            var tokenOpt = resetService.generateResetToken(username);
            if (tokenOpt.isEmpty()) {
                JOptionPane.showMessageDialog(this, "User not found or account is inactive.", "Not Found", JOptionPane.WARNING_MESSAGE);
                return;
            }
            String token = tokenOpt.get();
            JTextArea tokenArea = new JTextArea("Your password reset token is:\n\n" + token + "\n\n" +
                    "This token is valid for 30 minutes.");
            tokenArea.setEditable(false);
            tokenArea.setOpaque(false);
            tokenArea.setLineWrap(true);
            tokenArea.setWrapStyleWord(true);
            tokenField.setText(token);
            JOptionPane.showMessageDialog(this, tokenArea, "Password Reset Token", JOptionPane.INFORMATION_MESSAGE);
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to generate reset token: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    public boolean performReset() {
        String token = tokenField.getText().trim();
        String newPassword = new String(newPasswordField.getPassword());
        String confirmPassword = new String(confirmPasswordField.getPassword());

        if (token.isEmpty() || newPassword.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please enter the reset token and new password.", "Input Required", JOptionPane.WARNING_MESSAGE);
            return false;
        }
        if (!newPassword.equals(confirmPassword)) {
            JOptionPane.showMessageDialog(this, "Passwords do not match.", "Validation", JOptionPane.WARNING_MESSAGE);
            return false;
        }

        try {
            boolean success = resetService.resetPassword(token, newPassword);
            if (success) {
                JOptionPane.showMessageDialog(this, "Password has been reset successfully. You can now login with your new password.",
                        "Success", JOptionPane.INFORMATION_MESSAGE);
                return true;
            } else {
                JOptionPane.showMessageDialog(this, "Failed to reset password.", "Error", JOptionPane.ERROR_MESSAGE);
                return false;
            }
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
            return false;
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Failed to reset password: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            return false;
        }
    }
}