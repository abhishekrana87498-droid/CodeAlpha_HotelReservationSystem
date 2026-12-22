package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.AuditEntry;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.StyledTable;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class AdminAuditLogPanel extends JPanel {

    private final AdminController controller;
    private final DefaultTableModel tableModel;
    private final StyledTable table;

    private final JComboBox<String> actionCombo = new JComboBox<>(new String[]{
        "ALL", "LOGIN_SUCCESS", "LOGIN_FAILED", "LOGIN_LOCKED", "REGISTER",
        "CREATE_BOOKING", "CANCEL_BOOKING", "CHECK_IN", "CHECK_OUT",
        "CREATE_ROOM", "UPDATE_ROOM", "ACTIVATE_ROOM", "DEACTIVATE_ROOM", "DELETE_ROOM",
        "ACTIVATE_CUSTOMER", "DEACTIVATE_CUSTOMER", "UPDATE_PROFILE", "CHANGE_PASSWORD", "EXPORT_REPORT"
    });
    private final JComboBox<String> entityCombo = new JComboBox<>(new String[]{
        "ALL", "USER", "ROOM", "BOOKING", "REPORT"
    });
    private final JTextField searchField = new JTextField(16);
    private final JButton filterBtn = UiUtil.primaryButton("Filter", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT_HOVER);

    public AdminAuditLogPanel(AdminController controller) {
        this.controller = controller;
        String[] cols = {"ID", "Timestamp", "Actor", "Action", "Entity", "Entity ID", "Details"};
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

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JLabel title = new JLabel("System Audit Trail");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);
        top.add(title, BorderLayout.NORTH);

        AnimatedCard bar = new AnimatedCard(new FlowLayout(FlowLayout.LEFT, 10, 6));
        bar.setArc(10);
        bar.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);

        searchField.addActionListener(e -> refresh());
        filterBtn.addActionListener(e -> refresh());

        bar.add(new JLabel("Action:"));
        bar.add(actionCombo);
        bar.add(new JLabel("Entity:"));
        bar.add(entityCombo);
        bar.add(new JLabel("Search:"));
        bar.add(searchField);
        bar.add(filterBtn);
        top.add(bar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        table.getColumnModel().getColumn(0).setMaxWidth(65);
        table.getColumnModel().getColumn(5).setMaxWidth(80);

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setArc(10);
        tableCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.ADMIN_SURFACE), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);
    }

    public void refresh() {
        String action = String.valueOf(actionCombo.getSelectedItem());
        String entity = String.valueOf(entityCombo.getSelectedItem());
        String q = searchField.getText();

        SwingWorkerRunner.run(
            this,
            () -> filterBtn.setEnabled(false),
            () -> controller.searchAuditLogs(action, entity, q, 300),
            (List<AuditEntry> entries) -> {
                tableModel.setRowCount(0);
                for (AuditEntry a : entries) {
                    tableModel.addRow(new Object[]{
                        a.id(),
                        a.createdAt(),
                        a.actorUsername(),
                        a.action(),
                        a.entity(),
                        a.entityId() != null ? a.entityId() : "-",
                        a.details()
                    });
                }
            },
            () -> filterBtn.setEnabled(true)
        );
    }
}