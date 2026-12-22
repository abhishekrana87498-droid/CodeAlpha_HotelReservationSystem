package com.codealpha.hotel.view.admin;

import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.StatusBadgeRenderer;
import com.codealpha.hotel.view.common.StyledTable;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

public class CustomerHistoryDialog extends JDialog {

    public CustomerHistoryDialog(JFrame owner, User customer, List<BookingView> bookings) {
        super(owner, "Booking History — " + customer.fullName(), true);
        setSize(820, 440);
        setLocationRelativeTo(owner);

        JPanel root = new JPanel(new BorderLayout(0, 12));
        root.setBackground(ThemeManager.ADMIN_BG);
        root.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel header = new JLabel(
            customer.fullName() + " (@" + customer.username() + ")  ·  " + customer.email() + "  ·  " + customer.phone()
        );
        header.setFont(ThemeManager.sansFont(Font.BOLD, 14));
        header.setForeground(ThemeManager.ADMIN_TEXT);

        String[] cols = {"Code", "Room", "Check-In", "Check-Out", "Nights", "Amount", "Booking Status", "Payment"};
        DefaultTableModel model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        for (BookingView bv : bookings) {
            model.addRow(new Object[]{
                bv.bookingCode(),
                "Room " + bv.roomNumber() + " (" + bv.roomCategory() + ")",
                bv.checkIn(),
                bv.checkOut(),
                bv.nights(),
                MoneyUtil.formatPaise(bv.amount()),
                bv.status(),
                bv.paymentStatus()
            });
        }
        StyledTable table = new StyledTable(model);
        table.getColumnModel().getColumn(6).setCellRenderer(new StatusBadgeRenderer());
        table.getColumnModel().getColumn(7).setCellRenderer(new StatusBadgeRenderer());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        footer.setOpaque(false);
        JButton closeBtn = UiUtil.secondaryButton("Close", ThemeManager.ADMIN_TEXT, ThemeManager.ADMIN_BORDER);
        closeBtn.addActionListener(e -> dispose());
        footer.add(closeBtn);

        JPanel tableWrap = new JPanel(new BorderLayout());
        tableWrap.setBackground(Color.WHITE);
        tableWrap.setBorder(BorderFactory.createLineBorder(ThemeManager.ADMIN_BORDER));
        tableWrap.add(UiUtil.cleanScrollPane(table, Color.WHITE), BorderLayout.CENTER);

        root.add(header, BorderLayout.NORTH);
        root.add(tableWrap, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }
}