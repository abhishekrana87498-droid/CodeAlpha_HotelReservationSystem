package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.util.MoneyUtil;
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
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class AdminRoomsPanel extends JPanel {

    private final AdminController controller;
    private final DefaultTableModel tableModel;
    private final StyledTable table;

    private final JButton addBtn = UiUtil.primaryButton("+ Add Room", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT_HOVER);
    private final JButton refreshBtn = UiUtil.secondaryButton("Refresh", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
    private final JButton editBtn = UiUtil.secondaryButton("Edit Room", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT);
    private final JButton toggleBtn = UiUtil.secondaryButton("Deactivate", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
    private final JButton deleteBtn = UiUtil.primaryButton("Delete Room", ThemeManager.DANGER_FG, new java.awt.Color(0x7F1D1D));

    private List<Room> rooms = List.of();

    public AdminRoomsPanel(AdminController controller) {
        this.controller = controller;
        String[] cols = {"ID", "Room #", "Category", "Price / Night", "Capacity", "Floor", "Status", "Description"};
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

        JLabel title = new JLabel("Rooms & Pricing Management");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);

        JPanel topActions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topActions.setOpaque(false);
        addBtn.addActionListener(e -> openRoomDialog(null));
        refreshBtn.addActionListener(e -> refresh());
        topActions.add(refreshBtn);
        topActions.add(addBtn);

        header.add(title, BorderLayout.WEST);
        header.add(topActions, BorderLayout.EAST);

        table.getColumnModel().getColumn(0).setMaxWidth(60);
        table.getColumnModel().getColumn(4).setMaxWidth(85);
        table.getColumnModel().getColumn(5).setMaxWidth(65);
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateSelectionButtons());

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setArc(10);
        tableCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.ADMIN_SURFACE), BorderLayout.CENTER);

        JPanel bottomBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        bottomBar.setOpaque(false);
        editBtn.addActionListener(e -> {
            Room r = getSelectedRoom();
            if (r != null) {
                openRoomDialog(r);
            }
        });
        toggleBtn.addActionListener(e -> toggleRoomActive());
        deleteBtn.addActionListener(e -> deleteSelectedRoom());

        bottomBar.add(editBtn);
        bottomBar.add(toggleBtn);
        bottomBar.add(deleteBtn);

        add(header, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
        add(bottomBar, BorderLayout.SOUTH);
        updateSelectionButtons();
    }

    public void refresh() {
        SwingWorkerRunner.run(
            this,
            () -> refreshBtn.setEnabled(false),
            controller::listAllRooms,
            list -> {
                this.rooms = list;
                tableModel.setRowCount(0);
                for (Room r : list) {
                    tableModel.addRow(new Object[]{
                        r.id(),
                        r.number(),
                        r.category(),
                        MoneyUtil.formatPaise(r.pricePerNight()),
                        r.capacity(),
                        r.floor(),
                        r.active() ? "ACTIVE" : "INACTIVE",
                        r.description()
                    });
                }
                updateSelectionButtons();
            },
            () -> refreshBtn.setEnabled(true)
        );
    }

    private Room getSelectedRoom() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < rooms.size() ? rooms.get(modelRow) : null;
    }

    private void updateSelectionButtons() {
        Room sel = getSelectedRoom();
        boolean hasSel = sel != null;
        editBtn.setEnabled(hasSel);
        toggleBtn.setEnabled(hasSel);
        deleteBtn.setEnabled(hasSel);
        if (hasSel) {
            toggleBtn.setText(sel.active() ? "Deactivate" : "Activate");
        }
    }

    private void openRoomDialog(Room existing) {
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        RoomFormDialog dialog = new RoomFormDialog(owner, controller, existing);
        dialog.setVisible(true);
        if (dialog.isSaved()) {
            Toast.show(this, existing == null ? "Room added" : "Room updated", Toast.Type.SUCCESS);
            refresh();
        }
    }

    private void toggleRoomActive() {
        Room sel = getSelectedRoom();
        if (sel == null) {
            return;
        }
        boolean nextActive = !sel.active();
        SwingWorkerRunner.run(
            this,
            () -> toggleBtn.setEnabled(false),
            () -> {
                controller.setRoomActive(sel.id(), nextActive);
                return null;
            },
            ignored -> {
                Toast.show(this, "Room " + sel.number() + (nextActive ? " activated" : " deactivated"), Toast.Type.INFO);
                refresh();
            },
            this::updateSelectionButtons
        );
    }

    private void deleteSelectedRoom() {
        Room sel = getSelectedRoom();
        if (sel == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Delete Room " + sel.number() + "? (Rooms with bookings can only be deactivated.)",
            "Confirm Delete",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        SwingWorkerRunner.run(
            this,
            () -> deleteBtn.setEnabled(false),
            () -> {
                controller.deleteRoom(sel.id());
                return null;
            },
            ignored -> {
                Toast.show(this, "Room " + sel.number() + " deleted", Toast.Type.SUCCESS);
                refresh();
            },
            this::updateSelectionButtons
        );
    }
}