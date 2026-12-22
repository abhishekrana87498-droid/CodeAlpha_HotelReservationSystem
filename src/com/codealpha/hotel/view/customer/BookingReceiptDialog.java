package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.AnimatedCheckmark;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.nio.file.Path;
import java.util.Optional;

public class BookingReceiptDialog extends JDialog {

    private final CustomerController controller;
    private final BookingView booking;
    private final boolean playSuccessAnimation;

    public BookingReceiptDialog(
        JFrame owner,
        CustomerController controller,
        BookingView booking,
        boolean playSuccessAnimation
    ) {
        super(owner, "Reservation Receipt — " + booking.bookingCode(), true);
        this.controller = controller;
        this.booking = booking;
        this.playSuccessAnimation = playSuccessAnimation;

        setSize(500, playSuccessAnimation ? 600 : 520);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.CUST_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));

        JPanel header = new JPanel();
        header.setOpaque(false);
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));

        if (playSuccessAnimation) {
            AnimatedCheckmark checkmark = new AnimatedCheckmark();
            checkmark.setAlignmentX(Component.CENTER_ALIGNMENT);
            header.add(checkmark);
            header.add(Box.createVerticalStrut(6));
            checkmark.play();
        }

        JLabel title = new JLabel(playSuccessAnimation ? "Reservation Confirmed!" : "Booking Receipt");
        title.setFont(ThemeManager.serifFont(Font.BOLD, 22));
        title.setForeground(ThemeManager.CUST_TEXT);
        title.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel codeLbl = new JLabel("Confirmation Code: " + booking.bookingCode());
        codeLbl.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        codeLbl.setForeground(ThemeManager.CUST_ACCENT);
        codeLbl.setAlignmentX(Component.CENTER_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(codeLbl);

        JPanel card = new JPanel(new GridLayout(0, 2, 10, 9));
        card.setBackground(Color.WHITE);
        card.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 16, 18));

        addRow(card, "Guest", booking.customerName());
        addRow(card, "Room", "Room " + booking.roomNumber() + " (" + booking.roomCategory() + ")");
        addRow(card, "Floor", "Floor " + booking.roomFloor());
        addRow(card, "Check-In", DateUtil.formatDisplay(booking.checkIn()));
        addRow(card, "Check-Out", DateUtil.formatDisplay(booking.checkOut()));
        addRow(card, "Stay Duration", booking.nights() + (booking.nights() == 1 ? " night" : " nights"));
        addRow(card, "Rate / Night", MoneyUtil.formatPaise(booking.pricePerNight()));
        addRow(card, "Booking Status", booking.status().name());
        addRow(card, "Payment Method", booking.paymentMethod().displayName());
        addRow(card, "Payment Ref", booking.maskedReference());
        addRow(card, "Payment Status", booking.paymentStatus().name());
        addRow(card, "Total Amount", MoneyUtil.formatPaise(booking.amount()));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        actions.setOpaque(false);

        JButton exportBtn = UiUtil.secondaryButton(
            "Download Receipt (.xlsx)",
            ThemeManager.CUST_ACCENT,
            ThemeManager.CUST_ACCENT
        );
        exportBtn.addActionListener(e -> downloadExcel(exportBtn));

        JButton closeBtn = UiUtil.primaryButton(
            "Done",
            ThemeManager.CUST_ACCENT,
            ThemeManager.CUST_ACCENT_HOVER
        );
        closeBtn.addActionListener(e -> dispose());

        actions.add(exportBtn);
        actions.add(closeBtn);

        root.add(header, BorderLayout.NORTH);
        root.add(card, BorderLayout.CENTER);
        root.add(actions, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void downloadExcel(JButton btn) {
        Optional<Path> pathOpt = UiUtil.chooseSaveExcelFile(this, "receipt-" + booking.bookingCode() + ".xlsx");
        if (pathOpt.isEmpty()) {
            return;
        }
        Path target = pathOpt.get();
        SwingWorkerRunner.run(
            this,
            () -> btn.setEnabled(false),
            () -> controller.exportReceiptExcel(booking.bookingId(), target),
            saved -> Toast.show(this, "Receipt saved to " + saved.getFileName(), Toast.Type.SUCCESS),
            () -> btn.setEnabled(true)
        );
    }

    private static void addRow(JPanel card, String key, String value) {
        JLabel k = new JLabel(key);
        k.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        k.setForeground(ThemeManager.CUST_MUTED);

        JLabel v = new JLabel(value);
        v.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        v.setForeground(ThemeManager.CUST_TEXT);

        card.add(k);
        card.add(v);
    }
}