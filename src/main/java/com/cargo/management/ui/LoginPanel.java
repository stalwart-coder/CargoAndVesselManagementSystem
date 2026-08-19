package com.cargo.management.ui;

import com.cargo.management.dao.DaoException;
import com.cargo.management.model.User;
import com.cargo.management.service.AuthenticationService;
import com.cargo.management.service.PasswordResetService;
import com.cargo.management.service.ValidationException;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.Optional;
import java.util.function.Consumer;

public class LoginPanel extends JPanel {
    private final AuthenticationService authenticationService;
    private final PasswordResetService passwordResetService;
    private final Consumer<User> onLogin;
    private final JTextField usernameField;
    private final JPasswordField passwordField;

    public LoginPanel(AuthenticationService authenticationService, Consumer<User> onLogin) {
        this.authenticationService = authenticationService;
        this.passwordResetService = new PasswordResetService();
        this.onLogin = onLogin;
        this.usernameField = new JTextField(22);
        this.passwordField = new JPasswordField(22);

        setLayout(new BorderLayout());
        setBackground(new Color(238, 241, 245));
        add(buildForm(), BorderLayout.CENTER);
    }

    private Component buildForm() {
        JPanel wrapper = new JPanel(new GridBagLayout());
        wrapper.setOpaque(false);

        JPanel form = new JPanel(new GridBagLayout());
        form.setBackground(Color.WHITE);
        form.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(208, 214, 224)),
                BorderFactory.createEmptyBorder(28, 32, 28, 32)
        ));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(0, 0, 18, 0);

        JLabel title = new JLabel("Cargo and Vessel Management");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        form.add(title, gbc);

        gbc.gridy++;
        gbc.gridwidth = 1;
        gbc.insets = new Insets(0, 0, 8, 12);
        form.add(new JLabel("Username"), gbc);

        gbc.gridx = 1;
        usernameField.setPreferredSize(new Dimension(260, 32));
        form.add(usernameField, gbc);

        gbc.gridx = 0;
        gbc.gridy++;
        form.add(new JLabel("Password"), gbc);

        gbc.gridx = 1;
        passwordField.setPreferredSize(new Dimension(260, 32));
        form.add(passwordField, gbc);

        JButton loginButton = new JButton("Login");
        loginButton.addActionListener(event -> login());
        passwordField.addActionListener(event -> login());

        gbc.gridx = 1;
        gbc.gridy++;
        gbc.anchor = GridBagConstraints.EAST;
        gbc.insets = new Insets(14, 0, 0, 0);
        form.add(loginButton, gbc);

        // Password reset link
        gbc.gridx = 0;
        gbc.gridy++;
        gbc.gridwidth = 2;
        gbc.anchor = GridBagConstraints.WEST;
        gbc.insets = new Insets(8, 0, 0, 0);
        JButton forgotPasswordButton = new JButton("Forgot Password?");
        forgotPasswordButton.setBorderPainted(false);
        forgotPasswordButton.setContentAreaFilled(false);
        forgotPasswordButton.setForeground(new Color(41, 128, 185));
        forgotPasswordButton.setFont(forgotPasswordButton.getFont().deriveFont(Font.PLAIN, 12f));
        forgotPasswordButton.addActionListener(e -> showSimplePasswordReset());
        form.add(forgotPasswordButton, gbc);

        wrapper.add(form);
        return wrapper;
    }

    private void showSimplePasswordReset() {
        PasswordResetDialog dialog = new PasswordResetDialog(passwordResetService);

        JButton[] options = {new JButton("Request Token"), new JButton("Reset Password"), new JButton("Cancel")};
        options[0].addActionListener(e -> dialog.requestToken());
        options[1].addActionListener(e -> {
            if (dialog.performReset()) {
                JOptionPane.getRootFrame().dispose();
            }
        });

        int result = JOptionPane.showOptionDialog(this, dialog, "Password Reset",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE, null, options, options[0]);
    }

    private void login() {
        try {
            Optional<User> user = authenticationService.login(
                    usernameField.getText(),
                    new String(passwordField.getPassword())
            );

            if (user.isPresent()) {
                onLogin.accept(user.get());
            } else {
                JOptionPane.showMessageDialog(this, "Invalid username or password.", "Login Failed", JOptionPane.ERROR_MESSAGE);
            }
        } catch (ValidationException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
        } catch (DaoException ex) {
            String cause = ex.getCause() == null ? ex.getMessage() : ex.getCause().getMessage();
            JOptionPane.showMessageDialog(this, cause, "Database Error", JOptionPane.ERROR_MESSAGE);
        }
    }
}