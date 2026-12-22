package com.codealpha.hotel.view.common;

import com.codealpha.hotel.controller.AuthController;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Arrays;

public class RegisterPanel extends JPanel {

    private final AuthController authController;
    private final Runnable onBackToLogin;

    private final JTextField usernameField = new JTextField();
    private final JTextField fullNameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private final JButton registerButton = UiUtil.primaryButton(
        "Create Guest Account",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );

    public RegisterPanel(AuthController authController, Runnable onBackToLogin) {
        this.authController = authController;
        this.onBackToLogin = onBackToLogin;
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(26, 42, 26, 42));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel title = new JLabel("Guest Registration");
        title.setFont(ThemeManager.serifFont(Font.BOLD, 24));
        title.setForeground(ThemeManager.CUST_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Create a personal account to browse & book stays");
        subtitle.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        subtitle.setForeground(ThemeManager.CUST_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(4));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(16));

        addInput(form, "Username", usernameField);
        addInput(form, "Full Name", fullNameField);
        addInput(form, "Email Address", emailField);
        addInput(form, "Phone Number", phoneField);
        addInput(form, "Password (8+ chars, upper, lower, digit)", passwordField);
        addInput(form, "Confirm Password", confirmField);

        form.add(Box.createVerticalStrut(8));
        registerButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        registerButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        registerButton.addActionListener(e -> performRegister());
        form.add(registerButton);
        form.add(Box.createVerticalStrut(12));

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel already = new JLabel("Already have an account?");
        already.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        already.setForeground(ThemeManager.CUST_MUTED);

        JButton backLink = new JButton("Sign in");
        backLink.setBorderPainted(false);
        backLink.setContentAreaFilled(false);
        backLink.setFocusPainted(false);
        backLink.setForeground(ThemeManager.CUST_ACCENT);
        backLink.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        backLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        backLink.addActionListener(e -> onBackToLogin.run());

        footer.add(already);
        footer.add(backLink);
        form.add(footer);

        add(UiUtil.cleanScrollPane(form, Color.WHITE), BorderLayout.CENTER);
    }

    private void performRegister() {
        char[] pw = passwordField.getPassword();
        char[] confirm = confirmField.getPassword();
        if (!Arrays.equals(pw, confirm)) {
            Arrays.fill(pw, '\0');
            Arrays.fill(confirm, '\0');
            Toast.show(this, "Passwords do not match", Toast.Type.WARNING);
            return;
        }
        Arrays.fill(confirm, '\0');

        String username = usernameField.getText();
        String fullName = fullNameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();

        SwingWorkerRunner.run(
            this,
            () -> registerButton.setEnabled(false),
            () -> {
                try {
                    return authController.registerCustomer(username, fullName, email, phone, pw);
                } finally {
                    Arrays.fill(pw, '\0');
                }
            },
            created -> {
                clearFields();
                Toast.show(this, "Account created for " + created.username() + "! Please sign in.", Toast.Type.SUCCESS);
                onBackToLogin.run();
            },
            () -> registerButton.setEnabled(true)
        );
    }

    private void clearFields() {
        usernameField.setText("");
        fullNameField.setText("");
        emailField.setText("");
        phoneField.setText("");
        passwordField.setText("");
        confirmField.setText("");
    }

    private static void addInput(JPanel form, String labelText, JTextField field) {
        JLabel label = new JLabel(labelText);
        label.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        label.setForeground(ThemeManager.CUST_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setPreferredSize(new Dimension(320, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(label);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
        form.add(Box.createVerticalStrut(10));
    }
}