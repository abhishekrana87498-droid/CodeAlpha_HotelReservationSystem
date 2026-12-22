package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.controller.AdminController;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.service.ReportService;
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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public class AdminReportsPanel extends JPanel {

    private final AdminController controller;
    private final DatePickerField fromPicker = new DatePickerField(DateUtil.today().withDayOfMonth(1));
    private final DatePickerField toPicker = new DatePickerField(DateUtil.today().plusDays(30));

    private final JButton generateBtn = UiUtil.secondaryButton("Generate Report", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
    private final JButton exportBtn = UiUtil.primaryButton("Export to Excel (.xlsx)", ThemeManager.ADMIN_ACCENT, ThemeManager.ADMIN_ACCENT_HOVER);

    private final JLabel occupancyVal = new JLabel("0.0%");
    private final JLabel countVal = new JLabel("0");
    private final JLabel revenueVal = new JLabel("₹0.00");

    private final DefaultTableModel tableModel;
    private final StyledTable table;

    public AdminReportsPanel(AdminController controller) {
        this.controller = controller;
        String[] cols = {"Code", "Guest", "Room", "Category", "Check-In", "Check-Out", "Nights", "Amount", "Status"};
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

        JLabel title = new JLabel("Revenue & Occupancy Reports");
        title.setFont(ThemeManager.sansFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.ADMIN_TEXT);
        top.add(title, BorderLayout.NORTH);

        AnimatedCard bar = new AnimatedCard(new FlowLayout(FlowLayout.LEFT, 12, 6));
        bar.setArc(10);
        bar.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        bar.add(new JLabel("From:"));
        bar.add(fromPicker);
        bar.add(new JLabel("To:"));
        bar.add(toPicker);
        generateBtn.addActionListener(e -> refresh());
        exportBtn.addActionListener(e -> exportExcel());
        bar.add(generateBtn);
        bar.add(exportBtn);
        top.add(bar, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 14));
        center.setOpaque(false);

        JPanel metrics = new JPanel(new GridLayout(1, 3, 14, 0));
        metrics.setOpaque(false);
        metrics.add(metricCard("CURRENT OCCUPANCY", occupancyVal));
        metrics.add(metricCard("BOOKINGS IN RANGE", countVal));
        metrics.add(metricCard("ACTIVE REVENUE IN RANGE", revenueVal));

        table.getColumnModel().getColumn(8).setCellRenderer(new StatusBadgeRenderer());

        AnimatedCard tableCard = new AnimatedCard(new BorderLayout());
        tableCard.setArc(10);
        tableCard.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_BORDER);
        tableCard.add(UiUtil.cleanScrollPane(table, ThemeManager.ADMIN_SURFACE), BorderLayout.CENTER);

        center.add(metrics, BorderLayout.NORTH);
        center.add(tableCard, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);
    }

    public void refresh() {
        LocalDate from;
        LocalDate to;
        try {
            from = fromPicker.getDate();
            to = toPicker.getDate();
        } catch (IllegalArgumentException ex) {
            Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
            return;
        }

        SwingWorkerRunner.run(
            this,
            () -> generateBtn.setEnabled(false),
            () -> {
                ReportService.OccupancySummary occ = controller.getOccupancySummary();
                List<BookingView> rows = controller.getReportBookings(from, to);
                return new Object[]{occ, rows};
            },
            data -> {
                ReportService.OccupancySummary occ = (ReportService.OccupancySummary) data[0];
                @SuppressWarnings("unchecked")
                List<BookingView> rows = (List<BookingView>) data[1];

                occupancyVal.setText(String.format("%.1f%% (%d/%d rooms)", occ.occupancyPercent(), occ.occupiedToday(), occ.totalRooms()));
                countVal.setText(String.valueOf(rows.size()));

                long revenuePaise = rows.stream()
                    .filter(b -> b.status() != BookingStatus.CANCELLED)
                    .mapToLong(BookingView::amount)
                    .sum();
                revenueVal.setText(MoneyUtil.formatPaise(revenuePaise));

                tableModel.setRowCount(0);
                for (BookingView bv : rows) {
                    tableModel.addRow(new Object[]{
                        bv.bookingCode(),
                        bv.customerName(),
                        "Room " + bv.roomNumber(),
                        bv.roomCategory(),
                        bv.checkIn(),
                        bv.checkOut(),
                        bv.nights(),
                        MoneyUtil.formatPaise(bv.amount()),
                        bv.status()
                    });
                }
            },
            () -> generateBtn.setEnabled(true)
        );
    }

    private void exportExcel() {
        LocalDate from;
        LocalDate to;
        try {
            from = fromPicker.getDate();
            to = toPicker.getDate();
        } catch (IllegalArgumentException ex) {
            Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
            return;
        }
        String defaultName = "bookings-report-" + from + "-to-" + to + ".xlsx";
        Optional<Path> pathOpt = UiUtil.chooseSaveExcelFile(this, defaultName);
        if (pathOpt.isEmpty()) {
            return;
        }
        Path target = pathOpt.get();
        SwingWorkerRunner.run(
            this,
            () -> exportBtn.setEnabled(false),
            () -> controller.exportBookingsExcel(from, to, target),
            saved -> Toast.show(this, "Exported report to " + saved.getFileName(), Toast.Type.SUCCESS),
            () -> exportBtn.setEnabled(true)
        );
    }

    private static AnimatedCard metricCard(String label, JLabel value) {
        AnimatedCard card = new AnimatedCard(new BorderLayout(0, 6));
        card.setArc(10);
        card.setCardColors(ThemeManager.ADMIN_SURFACE, ThemeManager.ADMIN_BORDER, ThemeManager.ADMIN_ACCENT);
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 11));
        l.setForeground(ThemeManager.ADMIN_MUTED);
        value.setFont(ThemeManager.sansFont(Font.BOLD, 20));
        value.setForeground(ThemeManager.ADMIN_TEXT);
        card.add(l, BorderLayout.NORTH);
        card.add(value, BorderLayout.CENTER);
        return card;
    }
}