package com.codealpha.hotel.view.common;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.controller.AuthController;
import com.codealpha.hotel.model.User;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.util.function.Consumer;

public class AuthFrame extends JFrame {

    private static final String PAGE_LOGIN = "LOGIN";
    private static final String PAGE_REGISTER = "REGISTER";

    private final AuthController authController;
    private final Consumer<User> onAuthenticated;
    private final PageTransition pageTransition = new PageTransition();

    public AuthFrame(AuthController authController, Consumer<User> onAuthenticated) {
        super(AppConfig.APP_NAME + " — Sign In");
        this.authController = authController;
        this.onAuthenticated = onAuthenticated;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(900, 580);
        setMinimumSize(new Dimension(820, 540));
        setLocationRelativeTo(null);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new GridLayout(1, 2));

        JPanel brandPanel = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(
                    0, 0, ThemeManager.CUST_SIDEBAR,
                    getWidth(), getHeight(), new Color(0x5B2E22)
                );
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.dispose();
            }
        };
        brandPanel.setLayout(new BoxLayout(brandPanel, BoxLayout.Y_AXIS));
        brandPanel.setBorder(BorderFactory.createEmptyBorder(48, 42, 48, 42));

        JLabel badge = new JLabel("HOSPITALITY & OPERATIONS PLATFORM");
        badge.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        badge.setForeground(ThemeManager.CUST_GOLD);
        badge.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel heading = new JLabel("<html>CodeAlpha<br>Grand Hotel</html>");
        heading.setFont(ThemeManager.serifFont(Font.BOLD, 34));
        heading.setForeground(ThemeManager.CUST_BG);
        heading.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tagline = new JLabel(
            "<html>Warm, effortless stays for guests.<br>Real-time occupancy, bookings, and audit control for staff.</html>"
        );
        tagline.setFont(ThemeManager.sansFont(Font.PLAIN, 14));
        tagline.setForeground(new Color(0xE6D8CC));
        tagline.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel securityNote = new JLabel("<html>• PBKDF2-SHA256 secured credentials<br>• ACID transactional booking lock<br>• Offline SQLite persistence</html>");
        securityNote.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        securityNote.setForeground(new Color(0xCBB7A7));
        securityNote.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandPanel.add(badge);
        brandPanel.add(Box.createVerticalStrut(14));
        brandPanel.add(heading);
        brandPanel.add(Box.createVerticalStrut(18));
        brandPanel.add(tagline);
        brandPanel.add(Box.createVerticalGlue());
        brandPanel.add(securityNote);

        LoginPanel loginPanel = new LoginPanel(
            authController,
            this::handleAuthenticatedUser,
            () -> pageTransition.showPage(PAGE_REGISTER)
        );
        RegisterPanel registerPanel = new RegisterPanel(
            authController,
            () -> pageTransition.showPage(PAGE_LOGIN)
        );

        pageTransition.addPage(PAGE_LOGIN, loginPanel);
        pageTransition.addPage(PAGE_REGISTER, registerPanel);

        JPanel rightWrapper = new JPanel(new BorderLayout());
        rightWrapper.setBackground(Color.WHITE);
        rightWrapper.add(pageTransition, BorderLayout.CENTER);

        root.add(brandPanel);
        root.add(rightWrapper);
        setContentPane(root);
    }

    private void handleAuthenticatedUser(User user) {
        User resolvedUser = user;
        if (user.mustChangePassword()) {
            ForcePasswordChangeDialog dialog = new ForcePasswordChangeDialog(this, authController);
            dialog.setVisible(true);
            User updated = dialog.getUpdatedUser();
            if (updated == null) {
                authController.logout();
                Toast.show(this, "Password update is required before signing in.", Toast.Type.WARNING);
                return;
            }
            resolvedUser = updated;
        }
        dispose();
        onAuthenticated.accept(resolvedUser);
    }
}