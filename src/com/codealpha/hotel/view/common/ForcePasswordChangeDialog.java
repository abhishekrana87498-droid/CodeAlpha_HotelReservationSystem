package com.codealpha.hotel.view.common;

import com.codealpha.hotel.controller.AuthController;
import com.codealpha.hotel.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.util.Arrays;

public class ForcePasswordChangeDialog extends JDialog {

    private final AuthController authController;
    private final JPasswordField currentField = new JPasswordField();
    private final JPasswordField newField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();
    private final JButton saveBtn = UiUtil.primaryButton(
        "Update Password & Continue",
        ThemeManager.ADMIN_ACCENT,
        ThemeManager.ADMIN_ACCENT_HOVER
    );
    private User updatedUser;

    public ForcePasswordChangeDialog(JFrame owner, AuthController authController) {
        super(owner, "Password Change Required", true);
        this.authController = authController;
        setSize(430, 340);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Color.WHITE);
        root.setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);

        JLabel title = new JLabel("First-Login Security Update");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 17));
        title.setForeground(ThemeManager.ADMIN_TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel info = new JLabel("<html>Replace the one-time administrator password before entering the console.</html>");
        info.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        info.setForeground(ThemeManager.ADMIN_MUTED);
        info.setAlignmentX(Component.LEFT_ALIGNMENT);

        form.add(title);
        form.add(Box.createVerticalStrut(6));
        form.add(info);
        form.add(Box.createVerticalStrut(16));

        addPasswordRow(form, "One-Time / Current Password", currentField);
        addPasswordRow(form, "New Password (8+ chars, upper, lower, digit)", newField);
        addPasswordRow(form, "Confirm New Password", confirmField);

        form.add(Box.createVerticalStrut(10));
        saveBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        saveBtn.addActionListener(e -> submit());
        form.add(saveBtn);

        root.add(form, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void submit() {
        char[] cur = currentField.getPassword();
        char[] next = newField.getPassword();
        char[] conf = confirmField.getPassword();

        if (!Arrays.equals(next, conf)) {
            Arrays.fill(cur, '\0');
            Arrays.fill(next, '\0');
            Arrays.fill(conf, '\0');
            Toast.show(this, "New passwords do not match", Toast.Type.WARNING);
            return;
        }
        Arrays.fill(conf, '\0');

        SwingWorkerRunner.run(
            this,
            () -> saveBtn.setEnabled(false),
            () -> {
                try {
                    return authController.changePassword(cur, next);
                } finally {
                    Arrays.fill(cur, '\0');
                    Arrays.fill(next, '\0');
                }
            },
            user -> {
                this.updatedUser = user;
                dispose();
            },
            () -> saveBtn.setEnabled(true)
        );
    }

    public User getUpdatedUser() {
        return updatedUser;
    }

    private static void addPasswordRow(JPanel form, String labelText, JPasswordField field) {
        JLabel label = new JLabel(labelText);
        label.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        label.setForeground(ThemeManager.ADMIN_TEXT);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(label);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
        form.add(Box.createVerticalStrut(10));
    }
}