package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.StatusBadgeRenderer;
import com.codealpha.hotel.view.common.StyledTable;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class AdminCustomersPanel extends JPanel {

    private final AdminController controller;
    private final DefaultTableModel tableModel;
    private final StyledTable table;

    private final JTextField searchField = new JTextField(20);
    private final JButton searchBtn = UiUtil.primaryButton("Search", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT_HOVER);
    private final JButton refreshBtn = UiUtil.secondaryButton("Refresh", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
    private final JButton historyBtn = UiUtil.secondaryButton("View Booking History", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT);
    private final JButton toggleBtn = UiUtil.secondaryButton("Deactivate", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);

    private List<User> customers = List.of();

    public AdminCustomersPanel(AdminController controller) {
        this.controller = controller;
        String[] cols = {"ID", "Username", "Full Name", "Email", "Phone", "Status", "Registered At"};
        this.tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.table = new StyledTable(tableModel);
        buildUi();
        refresh();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.ADMIN_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("Registered Guests");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        searchField.addActionListener(e -> refresh());
        searchBtn.addActionListener(e -> refresh());
        refreshBtn.addActionListener(e -> {
            searchField.setText("");
            refresh();
        });
        controls.add(searchField);
        controls.add(searchBtn);
        controls.add(refreshBtn);

        header.add(title, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);

        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(5).setCellRenderer(new StatusBadgeRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setArc(10);
        tableCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.ADMIN_SURFACE), BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.setOpaque(false);
        historyBtn.addActionListener(e -> openHistory());
        toggleBtn.addActionListener(e -> toggleActive());
        bottomBar.add(historyBtn);
        bottomBar.add(toggleBtn);

        add(header, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);
        updateButtons();
    }

    public void refresh() {
        String q = searchField.getText();
        SwingWorkerRunner.run(
            this,
            () -> searchBtn.setEnabled(false),
            () -> controller.listCustomers(q),
            list -> {
                this.customers = list;
                tableModel.setRowCount(0);
                for (User u : list) {
                    tableModel.addRow(new Object[]{
                        u.id(),
                        u.username(),
                        u.fullName(),
                        u.email(),
                        u.phone(),
                        u.active() ? "ACTIVE" : "INACTIVE",
                        u.createdAt()
                    });
                }
                updateButtons();
            },
            () -> searchBtn.setEnabled(true)
        );
    }

    private User getSelectedCustomer() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < customers.size() ? customers.get(modelRow) : null;
    }

    private void updateButtons() {
        User sel = getSelectedCustomer();
        boolean hasSel = sel != null;
        historyBtn.setEnabled(hasSel);
        toggleBtn.setEnabled(hasSel);
        if (hasSel) {
            toggleBtn.setText(sel.active() ? "Deactivate Account" : "Reactivate Account");
        }
    }

    private void toggleActive() {
        User sel = getSelectedCustomer();
        if (sel == null) {
            return;
        }
        boolean next = !sel.active();
        SwingWorkerRunner.run(
            this,
            () -> toggleBtn.setEnabled(false),
            () -> {
                controller.setCustomerActive(sel.id(), next);
                return null;
            },
            ignored -> {
                Toast.show(
                    this,
                    "Customer @" + sel.username() + (next ? " reactivated" : " deactivated"),
                    Toast.Type.INFO
                );
                refresh();
            },
            this::updateButtons
        );
    }

    private void openHistory() {
        User sel = getSelectedCustomer();
        if (sel == null) {
            return;
        }
        SwingWorkerRunner.run(
            this,
            () -> historyBtn.setEnabled(false),
            () -> controller.getCustomerBookings(sel.id()),
            list -> {
                JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
                new CustomerHistoryDialog(owner, sel, list).setVisible(true);
            },
            this::updateButtons
        );
    }
}