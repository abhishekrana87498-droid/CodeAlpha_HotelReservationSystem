package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.service.BookingService;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.DatePickerField;
import com.codealpha.hotel.view.common.StatusBadgeRenderer;
import com.codealpha.hotel.view.common.StyledTable;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.time.LocalDate;
import java.util.List;

public class AdminBookingsPanel extends JPanel {

    private record RoomChoice(Long id, String label) {
        @Override
        public String toString() {
            return label;
        }
    }

    private final AdminController controller;
    private final DefaultTableModel tableModel;
    private final StyledTable table;

    private final JTextField searchField = new JTextField(16);
    private final JComboBox<String> statusCombo = new JComboBox<>(
        new String[]{"ALL", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"}
    );
    private final JComboBox<RoomChoice> roomCombo = new JComboBox<>();
    private final JCheckBox useDateFilter = new JCheckBox("Dates:", false);
    private final DatePickerField fromPicker = new DatePickerField(DateUtil.today().minusDays(7));
    private final DatePickerField toPicker = new DatePickerField(DateUtil.today().plusDays(30));

    private final JButton searchBtn = UiUtil.primaryButton("Filter", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT_HOVER);
    private final JButton resetBtn = UiUtil.secondaryButton("Reset", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
    private final JButton checkInBtn = UiUtil.primaryButton("Check In", new Color(0x059669), new Color(0x047857));
    private final JButton checkOutBtn = UiUtil.primaryButton("Check Out", new Color(0x2563EB), new Color(0x1D4ED8));
    private final JButton cancelBtn = UiUtil.primaryButton("Cancel Booking", ThemeManager.DANGER_FG, new Color(0x7F1D1D));

    private List<BookingView> bookings = List.of();

    public AdminBookingsPanel(AdminController controller) {
        this.controller = controller;
        String[] cols = {
            "Code", "Guest", "Phone", "Room", "Check-In", "Check-Out",
            "Nights", "Amount", "Booking Status", "Payment"
        };
        this.tableModel = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        this.table = new StyledTable(tableModel);
        buildUi();
        refreshRoomsAndBookings();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 12));
        setBackground(ThemeManager.ADMIN_BG);
        setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JLabel title = new JLabel("All Bookings & Front Desk");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);
        top.add(title, BorderLayout.NORTH);

        AnimatedCard filterCard = new AnimatedCard(new FlowLayout(FlowLayout.LEFT, 10, 6));
        filterCard.setArc(10);
        filterCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);

        searchField.setToolTipText("Code, guest name, username, or room number");
        searchField.addActionListener(e -> search());
        useDateFilter.setOpaque(false);

        filterCard.add(new JLabel("Search:"));
        filterCard.add(searchField);
        filterCard.add(new JLabel("Status:"));
        filterCard.add(statusCombo);
        filterCard.add(new JLabel("Room:"));
        filterCard.add(roomCombo);
        filterCard.add(useDateFilter);
        filterCard.add(fromPicker);
        filterCard.add(new JLabel("to"));
        filterCard.add(toPicker);

        searchBtn.addActionListener(e -> search());
        resetBtn.addActionListener(e -> resetFilters());
        filterCard.add(searchBtn);
        filterCard.add(resetBtn);

        top.add(filterCard, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(9).setCellRenderer(new StatusBadgeRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateActionStates());

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setArc(10);
        tableCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.ADMIN_SURFACE), BorderLayout.CENTER);
        add(tableCard, BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBar.setOpaque(false);
        checkInBtn.addActionListener(e -> performCheckIn());
        checkOutBtn.addActionListener(e -> performCheckOut());
        cancelBtn.addActionListener(e -> performCancel());

        actionBar.add(checkInBtn);
        actionBar.add(checkOutBtn);
        actionBar.add(cancelBtn);
        add(actionBar, BorderLayout.SOUTH);

        updateActionStates();
    }

    public void refreshRoomsAndBookings() {
        SwingWorkerRunner.run(
            this,
            null,
            controller::listAllRooms,
            rooms -> {
                Object prev = roomCombo.getSelectedItem();
                roomCombo.removeAllItems();
                roomCombo.addItem(new RoomChoice(null, "All Rooms"));
                for (Room r : rooms) {
                    roomCombo.addItem(new RoomChoice(r.id(), "Room " + r.number() + " (" + r.category() + ")"));
                }
                if (prev instanceof RoomChoice rc && rc.id() != null) {
                    for (int i = 0; i < roomCombo.getItemCount(); i++) {
                        if (rc.id().equals(roomCombo.getItemAt(i).id())) {
                            roomCombo.setSelectedIndex(i);
                            break;
                        }
                    }
                }
                search();
            },
            null
        );
    }

    public void search() {
        String query = searchField.getText();
        String statusStr = String.valueOf(statusCombo.getSelectedItem());
        BookingStatus status = "ALL".equals(statusStr) ? null : BookingStatus.valueOf(statusStr);
        RoomChoice rc = (RoomChoice) roomCombo.getSelectedItem();
        Long roomId = rc != null ? rc.id() : null;

        LocalDate from = null;
        LocalDate to = null;
        if (useDateFilter.isSelected()) {
            try {
                from = fromPicker.getDate();
                to = toPicker.getDate();
            } catch (IllegalArgumentException ex) {
                Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
                return;
            }
        }

        final LocalDate fDate = from;
        final LocalDate tDate = to;
        SwingWorkerRunner.run(
            this,
            () -> searchBtn.setEnabled(false),
            () -> controller.searchBookings(query, status, fDate, tDate, roomId),
            list -> {
                this.bookings = list;
                tableModel.setRowCount(0);
                for (BookingView bv : list) {
                    tableModel.addRow(new Object[]{
                        bv.bookingCode(),
                        bv.customerName() + " (@" + bv.customerUsername() + ")",
                        bv.customerPhone(),
                        "Room " + bv.roomNumber(),
                        bv.checkIn(),
                        bv.checkOut(),
                        bv.nights(),
                        MoneyUtil.formatPaise(bv.amount()),
                        bv.status(),
                        bv.paymentStatus()
                    });
                }
                updateActionStates();
            },
            () -> searchBtn.setEnabled(true)
        );
    }

    private void resetFilters() {
        searchField.setText("");
        statusCombo.setSelectedIndex(0);
        if (roomCombo.getItemCount() > 0) {
            roomCombo.setSelectedIndex(0);
        }
        useDateFilter.setSelected(false);
        search();
    }

    private BookingView getSelectedBooking() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < bookings.size() ? bookings.get(modelRow) : null;
    }

    private void updateActionStates() {
        BookingView sel = getSelectedBooking();
        checkInBtn.setEnabled(sel != null && sel.status() == BookingStatus.CONFIRMED);
        checkOutBtn.setEnabled(sel != null && sel.status() == BookingStatus.CHECKED_IN);
        cancelBtn.setEnabled(sel != null && sel.status() == BookingStatus.CONFIRMED);
    }

    private void performCheckIn() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        SwingWorkerRunner.run(
            this,
            () -> checkInBtn.setEnabled(false),
            () -> controller.checkIn(sel.bookingId()),
            updated -> {
                Toast.show(this, "Checked in " + updated.bookingCode(), Toast.Type.SUCCESS);
                search();
            },
            this::updateActionStates
        );
    }

    private void performCheckOut() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        SwingWorkerRunner.run(
            this,
            () -> checkOutBtn.setEnabled(false),
            () -> controller.checkOut(sel.bookingId()),
            updated -> {
                Toast.show(this, "Checked out " + updated.bookingCode() + " (Payment: " + updated.paymentStatus() + ")", Toast.Type.SUCCESS);
                search();
            },
            this::updateActionStates
        );
    }

    private void performCancel() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Cancel booking " + sel.bookingCode() + " on behalf of " + sel.customerName() + "?",
            "Cancel Guest Booking",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }
        SwingWorkerRunner.run(
            this,
            () -> cancelBtn.setEnabled(false),
            () -> controller.cancelBooking(sel.bookingId()),
            (BookingService.CancellationResult res) -> {
                Toast.show(this, "Cancelled " + res.booking().bookingCode() + " — " + res.refundMessage(), Toast.Type.INFO);
                search();
            },
            this::updateActionStates
        );
    }
}