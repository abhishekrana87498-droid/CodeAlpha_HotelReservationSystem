package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.service.BookingService;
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
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class MyBookingsPanel extends JPanel {

    private final CustomerController controller;
    private final Runnable onBookingsChanged;

    private final DefaultTableModel tableModel;
    private final StyledTable table;
    private final JComboBox<String> statusFilter = new JComboBox<>(
        new String[]{"ALL", "CONFIRMED", "CHECKED_IN", "CHECKED_OUT", "CANCELLED"}
    );
    private final JButton refreshBtn = UiUtil.secondaryButton("Refresh", ThemeManager.CUST_TEXT, ThemeManager.CUST_BORDER);
    private final JButton receiptBtn = UiUtil.secondaryButton("View Receipt", ThemeManager.CUST_ACCENT, ThemeManager.CUST_ACCENT);
    private final JButton downloadBtn = UiUtil.secondaryButton("Download .xlsx", ThemeManager.CUST_TEXT, ThemeManager.CUST_BORDER);
    private final JButton cancelBtn = UiUtil.primaryButton("Cancel Reservation", ThemeManager.DANGER_FG, new java.awt.Color(0x7F1D1D));

    private List<BookingView> allBookings = List.of();
    private List<BookingView> visibleBookings = List.of();

    public MyBookingsPanel(CustomerController controller, Runnable onBookingsChanged) {
        this.controller = controller;
        this.onBookingsChanged = onBookingsChanged;

        String[] cols = {
            "Code", "Room", "Category", "Check-In", "Check-Out",
            "Nights", "Amount", "Status", "Payment"
        };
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
        setBackground(ThemeManager.CUST_BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JLabel title = new JLabel("My Reservations");
        title.setFont(ThemeManager.serifFont(Font.BOLD, 24));
        title.setForeground(ThemeManager.CUST_TEXT);

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        controls.setOpaque(false);
        controls.add(new JLabel("Filter:"));
        statusFilter.addActionListener(e -> applyFilter());
        controls.add(statusFilter);
        refreshBtn.addActionListener(e -> refresh());
        controls.add(refreshBtn);

        header.add(title, BorderLayout.WEST);
        header.add(controls, BorderLayout.EAST);

        table.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());
        table.getSelectionModel().addListSelectionListener(e -> updateActionStates());

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.CUST_SURFACE), BorderLayout.CENTER);

        JPanel actionBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actionBar.setOpaque(false);

        receiptBtn.addActionListener(e -> openSelectedReceipt());
        downloadBtn.addActionListener(e -> downloadSelectedReceipt());
        cancelBtn.addActionListener(e -> cancelSelectedBooking());

        actionBar.add(receiptBtn);
        actionBar.add(downloadBtn);
        actionBar.add(cancelBtn);

        add(header, BorderLayout.NORTH);
        add(tableCard, BorderLayout.CENTER);
        add(actionBar, BorderLayout.SOUTH);
        updateActionStates();
    }

    public void refresh() {
        SwingWorkerRunner.run(
            this,
            () -> refreshBtn.setEnabled(false),
            controller::getMyBookings,
            list -> {
                this.allBookings = list;
                applyFilter();
            },
            () -> refreshBtn.setEnabled(true)
        );
    }

    private void applyFilter() {
        String selected = String.valueOf(statusFilter.getSelectedItem());
        visibleBookings = new ArrayList<>();
        tableModel.setRowCount(0);

        for (BookingView bv : allBookings) {
            if (!"ALL".equals(selected) && !bv.status().name().equals(selected)) {
                continue;
            }
            visibleBookings.add(bv);
            tableModel.addRow(new Object[]{
                bv.bookingCode(),
                "Room " + bv.roomNumber(),
                bv.roomCategory(),
                bv.checkIn(),
                bv.checkOut(),
                bv.nights(),
                MoneyUtil.formatPaise(bv.amount()),
                bv.status(),
                bv.paymentStatus()
            });
        }
        updateActionStates();
    }

    private BookingView getSelectedBooking() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < visibleBookings.size() ? visibleBookings.get(modelRow) : null;
    }

    private void updateActionStates() {
        BookingView sel = getSelectedBooking();
        boolean hasSel = sel != null;
        receiptBtn.setEnabled(hasSel);
        downloadBtn.setEnabled(hasSel);
        cancelBtn.setEnabled(hasSel && sel.status() == BookingStatus.CONFIRMED);
    }

    private void openSelectedReceipt() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        new BookingReceiptDialog(owner, controller, sel, false).setVisible(true);
    }

    private void downloadSelectedReceipt() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        Optional<Path> pathOpt = UiUtil.chooseSaveExcelFile(this, "receipt-" + sel.bookingCode() + ".xlsx");
        if (pathOpt.isEmpty()) {
            return;
        }
        Path target = pathOpt.get();
        SwingWorkerRunner.run(
            this,
            () -> downloadBtn.setEnabled(false),
            () -> controller.exportReceiptExcel(sel.bookingId(), target),
            saved -> Toast.show(this, "Receipt saved to " + saved.getFileName(), Toast.Type.SUCCESS),
            this::updateActionStates
        );
    }

    private void cancelSelectedBooking() {
        BookingView sel = getSelectedBooking();
        if (sel == null) {
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
            this,
            "Cancel reservation " + sel.bookingCode() + " for Room " + sel.roomNumber()
                + " (" + sel.checkIn() + " to " + sel.checkOut() + ")?",
            "Confirm Cancellation",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.QUESTION_MESSAGE
        );
        if (confirm != JOptionPane.YES_OPTION) {
            return;
        }

        SwingWorkerRunner.run(
            this,
            () -> cancelBtn.setEnabled(false),
            () -> controller.cancelBooking(sel.bookingId()),
            (BookingService.CancellationResult res) -> {
                JOptionPane.showMessageDialog(
                    this,
                    "Reservation " + res.booking().bookingCode() + " has been cancelled.\n\n" + res.refundMessage(),
                    "Cancellation & Refund Status",
                    JOptionPane.INFORMATION_MESSAGE
                );
                Toast.show(this, "Booking cancelled", Toast.Type.INFO);
                refresh();
                onBookingsChanged.run();
            },
            this::updateActionStates
        );
    }
}