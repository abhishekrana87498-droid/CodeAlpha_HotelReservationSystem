package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.config.AppConfig;
import com.codealpha.hotel.controller.CustomerController;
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
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.util.LinkedHashMap;
import java.util.Map;

public class CustomerFrame extends JFrame {

    private static final String PAGE_HOME = "HOME";
    private static final String PAGE_BROWSE = "BROWSE";
    private static final String PAGE_BOOKINGS = "BOOKINGS";
    private static final String PAGE_PROFILE = "PROFILE";

    private final CustomerController controller;
    private final Runnable onLogout;

    private final PageTransition pageTransition = new PageTransition();
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private final JLabel userNameLabel = new JLabel();

    private CustomerHomePanel homePanel;
    private BrowseBookPanel browsePanel;
    private MyBookingsPanel bookingsPanel;
    private CustomerProfilePanel profilePanel;

    public CustomerFrame(CustomerController controller, Runnable onLogout) {
        super(AppConfig.APP_NAME + " â€” Guest Portal");
        this.controller = controller;
        this.onLogout = onLogout;

        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1120, 650); setExtendedState(JFrame.MAXIMIZED_BOTH);
        setMinimumSize(new Dimension(1040, 660));
        setLocationRelativeTo(null);
        buildUi();
        switchTo(PAGE_HOME);
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(ThemeManager.CUST_BG);

        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setPreferredSize(new Dimension(235, 0));
        sidebar.setBackground(ThemeManager.CUST_SIDEBAR);
        sidebar.setBorder(BorderFactory.createEmptyBorder(26, 18, 22, 18));

        JPanel brandBox = new JPanel();
        brandBox.setOpaque(false);
        brandBox.setLayout(new BoxLayout(brandBox, BoxLayout.Y_AXIS));

        JLabel brand = new JLabel("<html>CodeAlpha<br>Grand Hotel</html>");
        brand.setFont(ThemeManager.serifFont(Font.BOLD, 22));
        brand.setForeground(ThemeManager.CUST_BG);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel portalTag = new JLabel("GUEST PORTAL");
        portalTag.setFont(ThemeManager.sansFont(Font.BOLD, 10));
        portalTag.setForeground(ThemeManager.CUST_GOLD);
        portalTag.setAlignmentX(Component.LEFT_ALIGNMENT);

        brandBox.add(portalTag);
        brandBox.add(Box.createVerticalStrut(6));
        brandBox.add(brand);
        brandBox.add(Box.createVerticalStrut(26));

        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));

        addNavItem(navList, PAGE_HOME, "Home");
        addNavItem(navList, PAGE_BROWSE, "Browse & Book");
        addNavItem(navList, PAGE_BOOKINGS, "My Bookings");
        addNavItem(navList, PAGE_PROFILE, "Profile");

        JPanel topSidebar = new JPanel(new BorderLayout());
        topSidebar.setOpaque(false);
        topSidebar.add(brandBox, BorderLayout.NORTH);
        topSidebar.add(navList, BorderLayout.CENTER);

        JPanel bottomSidebar = new JPanel();
        bottomSidebar.setOpaque(false);
        bottomSidebar.setLayout(new BoxLayout(bottomSidebar, BoxLayout.Y_AXIS));

        userNameLabel.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        userNameLabel.setForeground(ThemeManager.CUST_BG);
        userNameLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        refreshUserLabel();

        JButton logoutBtn = new JButton("Sign Out");
        logoutBtn.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        logoutBtn.setForeground(new Color(0xFADBD4));
        logoutBtn.setBackground(ThemeManager.CUST_SIDEBAR_ACTIVE);
        logoutBtn.setFocusPainted(false);
        logoutBtn.setBorderPainted(false);
        logoutBtn.setOpaque(true);
        logoutBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        logoutBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        logoutBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        logoutBtn.addActionListener(e -> {
            controller.logout();
            dispose();
            onLogout.run();
        });

        bottomSidebar.add(userNameLabel);
        bottomSidebar.add(Box.createVerticalStrut(10));
        bottomSidebar.add(logoutBtn);

        sidebar.add(topSidebar, BorderLayout.NORTH);
        sidebar.add(bottomSidebar, BorderLayout.SOUTH);

        homePanel = new CustomerHomePanel(controller, (in, out, category) -> {
            switchTo(PAGE_BROWSE);
            browsePanel.applySearchCriteria(in, out, category);
        });
        browsePanel = new BrowseBookPanel(controller, () -> {
            homePanel.refresh();
            bookingsPanel.refresh();
        });
        bookingsPanel = new MyBookingsPanel(controller, () -> {
            homePanel.refresh();
            browsePanel.performSearch();
        });
        profilePanel = new CustomerProfilePanel(controller, () -> {
            refreshUserLabel();
            homePanel.refresh();
        });

        pageTransition.addPage(PAGE_HOME, homePanel);
        pageTransition.addPage(PAGE_BROWSE, browsePanel);
        pageTransition.addPage(PAGE_BOOKINGS, bookingsPanel);
        pageTransition.addPage(PAGE_PROFILE, profilePanel);

        root.add(sidebar, BorderLayout.WEST);
        root.add(pageTransition, BorderLayout.CENTER);
        setContentPane(root);
    }

    private void addNavItem(JPanel container, String pageKey, String label) {
        JButton btn = new JButton(label);
        btn.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFocusPainted(false);
        btn.setBorderPainted(false);
        btn.setOpaque(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        btn.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 14));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> switchTo(pageKey));

        navButtons.put(pageKey, btn);
        container.add(btn);
        container.add(Box.createVerticalStrut(6));
    }

    private void switchTo(String pageKey) {
        for (Map.Entry<String, JButton> entry : navButtons.entrySet()) {
            boolean active = entry.getKey().equals(pageKey);
            JButton b = entry.getValue();
            b.setBackground(active ? ThemeManager.CUST_ACCENT : ThemeManager.CUST_SIDEBAR);
            b.setForeground(active ? Color.WHITE : new Color(0xDFD2C8));
        }
        pageTransition.showPage(pageKey);

        switch (pageKey) {
            case PAGE_HOME -> homePanel.refresh();
            case PAGE_BOOKINGS -> bookingsPanel.refresh();
            case PAGE_PROFILE -> profilePanel.loadUser();
            default -> {
            }
        }
    }

    private void refreshUserLabel() {
        User u = controller.getCurrentUser();
        userNameLabel.setText(u != null ? "Guest: " + u.fullName() : "Guest");
    }
}