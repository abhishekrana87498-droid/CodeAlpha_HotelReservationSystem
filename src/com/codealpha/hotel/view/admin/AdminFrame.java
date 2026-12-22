package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.view.common.PageTransition;
import com.codealpha.hotel.view.common.ThemeManager;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.LinkedHashMap;
import java.util.Map;

public class AdminFrame extends JFrame {

    private static final String PAGE_DASHBOARD = "DASHBOARD";
    private static final String PAGE_ROOMS = "ROOMS";
    private static final String PAGE_BOOKINGS = "BOOKINGS";
    private static final String PAGE_CUSTOMERS = "CUSTOMERS";
    private static final String PAGE_REPORTS = "REPORTS";
    private static final String PAGE_AUDIT = "AUDIT";

    private final AdminController controller;
    private final Runnable onLogout;

    private final PageTransition pageTransition = new PageTransition();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final SidebarNavPanel navContainer = new SidebarNavPanel();

    private AdminDashboardPanel dashboardPanel;
    private AdminRoomsPanel roomsPanel;
    private AdminBookingsPanel bookingsPanel;
    private AdminCustomersPanel customersPanel;
    private AdminReportsPanel reportsPanel;
    private AdminAuditLogPanel auditPanel;

    public AdminFrame(AdminController controller, Runnable onLogout) {
        super(AppConfig.APP_NAME + " â€” Admin Console");
        this.controller = controller;
        this.onLogout = onLogout;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 650); setExtendedState(JFrame.MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
        buildUi();
        switchTo(PAGE_DASHBOARD);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.ADMIN_BG);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(232, 0));
        sidebar.setBackground(ThemeManager.ADMIN_SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));
        brandBox.setBorder(BorderFactory.createEmptyBorder(0, 6, 18, 6));

        JLabel tag = new JLabel("OPERATIONS CONSOLE");
        tag.setFont(ThemeManager.sansFont(Font.BOLD, 10));
        tag.setForeground(ThemeManager.ADMIN_ACCENT);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel title = new JLabel("CodeAlpha Admin");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 19));
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandBox.add(tag);
        brandBox.add(Box.createVerticalStrut(4));
        brandBox.add(title);

        addNavItem(PAGE_DASHBOARD, "Dashboard");
        addNavItem(PAGE_ROOMS, "Rooms & Pricing");
        addNavItem(PAGE_BOOKINGS, "All Bookings");
        addNavItem(PAGE_CUSTOMERS, "Customers");
        addNavItem(PAGE_REPORTS, "Reports & Excel");
        addNavItem(PAGE_AUDIT, "Audit Log");

        JPanel topSidebar = new JPanel(new BorderLayout());
        topSidebar.setOpaque(false);
        topSidebar.add(brandBox, BorderLayout.NORTH);
        topSidebar.add(navContainer, BorderLayout.CENTER);

        JPanel bottomSidebar = new JPanel();
        bottomSidebar.setOpaque(false);
        bottomSidebar.setLayout(new BoxLayout(bottomSidebar, BoxLayout.Y_AXIS));
        bottomSidebar.setBorder(BorderFactory.createEmptyBorder(0, 6, 0, 6));

        User admin = controller.getCurrentUser();
        JLabel adminLabel = new JLabel("Signed in: " + (admin != null ? admin.username() : "admin"));
        adminLabel.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        adminLabel.setForeground(new Color(0x94A3B8));
        adminLabel.setAlignmentX(Component.LEFT_ALIGNMENT);

        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        logoutBtn.setForeground(Color.WHITE);
        logoutBtn.setBackground(ThemeManager.ADMIN_SIDEBAR_HOVER);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setOpaque(true);
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            controller.logout();
            dispose();
            onLogout.run();
        });

        bottomSidebar.add(adminLabel);
        bottomSidebar.add(Box.createVerticalStrut(8));
        bottomSidebar.add(logoutBtn);

        sidebar.add(topSidebar, BorderLayout.NORTH);
        sidebar.add(bottomSidebar, BorderLayout.SOUTH);

        dashboardPanel = new AdminDashboardPanel(controller);
        roomsPanel = new AdminRoomsPanel(controller);
        bookingsPanel = new AdminBookingsPanel(controller);
        customersPanel = new AdminCustomersPanel(controller);
        reportsPanel = new AdminReportsPanel(controller);
        auditPanel = new AdminAuditLogPanel(controller);

        pageTransition.addPage(PAGE_DASHBOARD, dashboardPanel);
        pageTransition.addPage(PAGE_ROOMS, roomsPanel);
        pageTransition.addPage(PAGE_BOOKINGS, bookingsPanel);
        pageTransition.addPage(PAGE_CUSTOMERS, customersPanel);
        pageTransition.addPage(PAGE_REPORTS, reportsPanel);
        pageTransition.addPage(PAGE_AUDIT, auditPanel);

        root.add(sidebar, BorderLayout.WEST);
        root.add(pageTransition, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavItem(String key, String label) {
        JButton btn = new JButton(label);
        btn.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setContentAreaFilled(false);
        btn.setOpaque(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setPreferredSize(new Dimension(200, 40));
        btn.setBorder(BorderFactory.createEmptyBorder(8, 16, 8, 12));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchTo(key));

        navButtons.put(key, btn);
        navContainer.add(btn);
        navContainer.add(Box.createVerticalStrut(4));
    }

    private void switchTo(String key) {
        JButton activeBtn = navButtons.get(key);
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(key);
            entry.getValue().setForeground(active ? Color.WHITE : new Color(0x94A3B8));
        }
        if (activeBtn != null) {
            SwingUtilities.invokeLater(() -> navContainer.animateIndicatorTo(activeBtn));
        }

        pageTransition.showPage(key);
        switch (key) {
            case PAGE_DASHBOARD -> dashboardPanel.refresh();
            case PAGE_ROOMS -> roomsPanel.refresh();
            case PAGE_BOOKINGS -> bookingsPanel.refreshRoomsAndBookings();
            case PAGE_CUSTOMERS -> customersPanel.refresh();
            case PAGE_REPORTS -> reportsPanel.refresh();
            case PAGE_AUDIT -> auditPanel.refresh();
            default -> {
            }
        }
    }

    private static class SidebarNavPanel extends JPanel {
        private float indicatorY = -1f;
        private int indicatorH = 40;
        private Timer slideTimer;

        SidebarNavPanel() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        }

        void animateIndicatorTo(JButton btn) {
            int targetY = btn.getY();
            indicatorH = Math.max(36, btn.getHeight());
            if (indicatorY < 0) {
                indicatorY = targetY;
                repaint();
                return;
            }
            if (slideTimer != null && slideTimer.isRunning()) {
                slideTimer.stop();
            }
            float startY = indicatorY;
            long startTime = System.currentTimeMillis();
            slideTimer = new Timer(16, e -> {
                float t = Math.min(1f, (System.currentTimeMillis() - startTime) / 180f);
                float eased = 1f - (float) Math.pow(1f - t, 3);
                indicatorY = startY + (targetY - startY) * eased;
                repaint();
                if (t >= 1f) {
                    indicatorY = targetY;
                    slideTimer.stop();
                }
            });
            slideTimer.start();
        }

        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (indicatorY >= 0) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int y = Math.round(indicatorY);
                g2.setColor(ThemeManager.ADMIN_SIDEBAR_HOVER);
                g2.fillRoundRect(0, y, getWidth(), indicatorH, 8, 8);
                g2.setColor(ThemeManager.ADMIN_ACCENT);
                g2.fillRoundRect(0, y + 6, 4, indicatorH - 12, 4, 4);
                g2.dispose();
            }
        }
    }
}