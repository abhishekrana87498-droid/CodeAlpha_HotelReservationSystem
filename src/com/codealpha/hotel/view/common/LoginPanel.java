package com.codealpha.hotel.view.common;

import com.codealpha.hotel.controller.AuthController;
import com.codealpha.hotel.model.User;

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
import java.util.function.Consumer;

public class LoginPanel extends JPanel {

    private final AuthController authController;
    private final Consumer<User> onLoginSuccess;
    private final Runnable onGoToRegister;

    private final JTextField usernameField = new JTextField();
    private final JPasswordField passwordField = new JPasswordField();
    private final JButton loginButton = UiUtil.primaryButton(
        "Sign In",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );

    public LoginPanel(
        AuthController authController,
        Consumer<User> onLoginSuccess,
        Runnable onGoToRegister
    ) {
        this.authController = authController;
        this.onLoginSuccess = onLoginSuccess;
        this.onGoToRegister = onGoToRegister;
        buildUi();
    }

    private void buildUi() {
        setLayout(new BorderLayout());
        setBackground(Color.WHITE);
        setBorder(BorderFactory.createEmptyBorder(36, 42, 36, 42));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel title = new JLabel("Welcome Back");
        title.setFont(ThemeManager.serifFont(Font.BOLD, 26));
        title.setForeground(ThemeManager.CUST_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel("Sign in to access your reservations or hotel console");
        subtitle.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        subtitle.setForeground(ThemeManager.CUST_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(6));
        form.add(subtitle);
        form.add(Box.createVerticalStrut(28));

        form.add(fieldLabel("Username"));
        form.add(Box.createVerticalStrut(6));
        configureInput(usernameField);
        form.add(usernameField);
        form.add(Box.createVerticalStrut(16));

        form.add(fieldLabel("Password"));
        form.add(Box.createVerticalStrut(6));
        configureInput(passwordField);
        passwordField.addActionListener(e -> performLogin());
        form.add(passwordField);
        form.add(Box.createVerticalStrut(24));

        loginButton.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        loginButton.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginButton.addActionListener(e -> performLogin());
        form.add(loginButton);
        form.add(Box.createVerticalStrut(18));

        JPanel footer = new JPanel();
        footer.setOpaque(false);
        footer.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel prompt = new JLabel("New guest?");
        prompt.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        prompt.setForeground(ThemeManager.CUST_MUTED);

        JButton registerLink = new JButton("Create a customer account");
        registerLink.setBorderPainted(false);
        registerLink.setContentAreaFilled(false);
        registerLink.setFocusPainted(false);
        registerLink.setForeground(ThemeManager.CUST_ACCENT);
        registerLink.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        registerLink.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        registerLink.addActionListener(e -> onGoToRegister.run());

        footer.add(prompt);
        footer.add(registerLink);
        form.add(footer);

        add(form, BorderLayout.CENTER);
    }

    private void performLogin() {
        String username = usernameField.getText();
        char[] password = passwordField.getPassword();
        SwingWorkerRunner.run(
            this,
            () -> loginButton.setEnabled(false),
            () -> {
                try {
                    return authController.login(username, password);
                } finally {
                    Arrays.fill(password, '\0');
                }
            },
            user -> {
                passwordField.setText("");
                onLoginSuccess.accept(user);
            },
            () -> loginButton.setEnabled(true)
        );
    }

    private static JLabel fieldLabel(String text) {
        JLabel label = new JLabel(text);
        label.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        label.setForeground(ThemeManager.CUST_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    private static void configureInput(JTextField field) {
        field.setFont(ThemeManager.sansFont(Font.PLAIN, 14));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        field.setPreferredSize(new Dimension(320, 38));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
    }
}