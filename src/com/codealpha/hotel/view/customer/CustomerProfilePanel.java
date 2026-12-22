package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.util.Arrays;

public class CustomerProfilePanel extends JPanel {

    private final CustomerController controller;
    private final Runnable onProfileUpdated;

    private final JTextField usernameField = new JTextField();
    private final JTextField fullNameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JButton saveProfileBtn = UiUtil.primaryButton(
        "Save Profile",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );

    private final JPasswordField currentPwField = new JPasswordField();
    private final JPasswordField newPwField = new JPasswordField();
    private final JPasswordField confirmPwField = new JPasswordField();
    private final JButton changePwBtn = UiUtil.primaryButton(
        "Update Password",
        ThemeManager.CUST_SIDEBAR,
        ThemeManager.CUST_SIDEBAR_ACTIVE
    );

    public CustomerProfilePanel(CustomerController controller, Runnable onProfileUpdated) {
        this.controller = controller;
        this.onProfileUpdated = onProfileUpdated;
        buildUi();
        loadUser();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 16));
        setBackground(ThemeManager.CUST_BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JLabel title = new JLabel("My Profile & Security");
        title.setFont(ThemeManager.serifFont(Font.BOLD, 24));
        title.setForeground(ThemeManager.CUST_TEXT);
        add(title, BorderLayout.NORTH);

        JPanel grid = new JPanel(new GridLayout(1, 2, 18, 0));
        grid.setOpaque(false);

        AnimatedCard profileCard = new AnimatedCard(new BorderLayout(0, 14));
        profileCard.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        JLabel pTitle = new JLabel("Personal Details");
        pTitle.setFont(ThemeManager.serifFont(Font.BOLD, 18));
        pTitle.setForeground(ThemeManager.CUST_TEXT);

        JPanel pForm = new JPanel();
        pForm.setOpaque(false);
        pForm.setLayout(new BoxLayout(pForm, BoxLayout.Y_AXIS));

        usernameField.setEditable(false);
        usernameField.setBackground(ThemeManager.CUST_BG);
        addField(pForm, "Username (cannot be changed)", usernameField);
        addField(pForm, "Full Name", fullNameField);
        addField(pForm, "Email Address", emailField);
        addField(pForm, "Phone Number", phoneField);
        pForm.add(Box.createVerticalStrut(10));
        saveProfileBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        saveProfileBtn.addActionListener(e -> saveProfile());
        pForm.add(saveProfileBtn);

        profileCard.add(pTitle, BorderLayout.NORTH);
        profileCard.add(pForm, BorderLayout.CENTER);

        AnimatedCard pwCard = new AnimatedCard(new BorderLayout(0, 14));
        pwCard.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        JLabel pwTitle = new JLabel("Change Password");
        pwTitle.setFont(ThemeManager.serifFont(Font.BOLD, 18));
        pwTitle.setForeground(ThemeManager.CUST_TEXT);

        JPanel pwForm = new JPanel();
        pwForm.setOpaque(false);
        pwForm.setLayout(new BoxLayout(pwForm, BoxLayout.Y_AXIS));
        addField(pwForm, "Current Password", currentPwField);
        addField(pwForm, "New Password (8+ chars, upper, lower, digit)", newPwField);
        addField(pwForm, "Confirm New Password", confirmPwField);
        pwForm.add(Box.createVerticalStrut(10));
        changePwBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        changePwBtn.addActionListener(e -> changePassword());
        pwForm.add(changePwBtn);

        pwCard.add(pwTitle, BorderLayout.NORTH);
        pwCard.add(pwForm, BorderLayout.CENTER);

        grid.add(profileCard);
        grid.add(pwCard);

        JPanel wrapper = new JPanel(new BorderLayout());
        wrapper.setOpaque(false);
        wrapper.add(grid, BorderLayout.NORTH);
        add(wrapper, BorderLayout.CENTER);
    }

    public void loadUser() {
        User u = controller.getCurrentUser();
        if (u != null) {
            usernameField.setText(u.username());
            fullNameField.setText(u.fullName());
            emailField.setText(u.email());
            phoneField.setText(u.phone());
        }
    }

    private void saveProfile() {
        String name = fullNameField.getText();
        String email = emailField.getText();
        String phone = phoneField.getText();
        SwingWorkerRunner.run(
            this,
            () -> saveProfileBtn.setEnabled(false),
            () -> controller.updateProfile(name, email, phone),
            updated -> {
                loadUser();
                onProfileUpdated.run();
                Toast.show(this, "Profile details saved", Toast.Type.SUCCESS);
            },
            () -> saveProfileBtn.setEnabled(true)
        );
    }

    private void changePassword() {
        char[] cur = currentPwField.getPassword();
        char[] next = newPwField.getPassword();
        char[] conf = confirmPwField.getPassword();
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
            () -> changePwBtn.setEnabled(false),
            () -> {
                try {
                    return controller.changePassword(cur, next);
                } finally {
                    Arrays.fill(cur, '\0');
                    Arrays.fill(next, '\0');
                }
            },
            updated -> {
                currentPwField.setText("");
                newPwField.setText("");
                confirmPwField.setText("");
                Toast.show(this, "Password updated successfully", Toast.Type.SUCCESS);
            },
            () -> changePwBtn.setEnabled(true)
        );
    }

    private static void addField(JPanel form, String label, JTextField field) {
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.CUST_TEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        field.setPreferredSize(new Dimension(260, 36));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(l);
        form.add(Box.createVerticalStrut(4));
        form.add(field);
        form.add(Box.createVerticalStrut(12));
    }
}