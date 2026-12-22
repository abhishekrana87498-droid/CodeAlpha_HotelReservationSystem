package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.PaymentMethod;
import com.codealpha.hotel.model.Room;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.LuhnValidator;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;

public class PaymentDialog extends JDialog {

    private final CustomerController controller;
    private final Room room;
    private final LocalDate checkIn;
    private final LocalDate checkOut;
    private final int nights;
    private final long totalPaise;

    private final JRadioButton cardRadio = new JRadioButton("Credit / Debit Card (Luhn verified)", true);
    private final JRadioButton upiRadio = new JRadioButton("UPI Instant");
    private final JRadioButton hotelRadio = new JRadioButton("Pay at Hotel Desk");

    private final CardLayout methodCards = new CardLayout();
    private final JPanel methodPanel = new JPanel(methodCards);

    private final JTextField cardNumberField = new JTextField();
    private final JTextField expiryField = new JTextField();
    private final JPasswordField cvvField = new JPasswordField();
    private final JTextField upiField = new JTextField();

    private final JButton payBtn = UiUtil.primaryButton(
        "Confirm & Pay",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );
    private BookingView confirmedBooking;

    public PaymentDialog(
        JFrame owner,
        CustomerController controller,
        Room room,
        LocalDate checkIn,
        LocalDate checkOut
    ) {
        super(owner, "Complete Reservation Payment", true);
        this.controller = controller;
        this.room = room;
        this.checkIn = checkIn;
        this.checkOut = checkOut;
        this.nights = DateUtil.nightsBetween(checkIn, checkOut);
        this.totalPaise = room.pricePerNight() * nights;

        setSize(490, 480);
        setLocationRelativeTo(owner);
        setResizable(false);
        buildUi();
    }

    private void buildUi() {
        JPanel root = new JPanel(new BorderLayout(0, 14));
        root.setBackground(ThemeManager.CUST_BG);
        root.setBorder(BorderFactory.createEmptyBorder(20, 22, 20, 22));

        JPanel summary = new JPanel(new GridLayout(0, 2, 8, 6));
        summary.setBackground(Color.WHITE);
        summary.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 14, 16));
        summary.add(muted("Room"));
        summary.add(bold("Room " + room.number() + " · " + room.category()));
        summary.add(muted("Dates"));
        summary.add(bold(DateUtil.formatIso(checkIn) + " to " + DateUtil.formatIso(checkOut) + " (" + nights + "n)"));
        summary.add(muted("Total Payable"));
        JLabel amtLabel = bold(MoneyUtil.formatPaise(totalPaise));
        amtLabel.setForeground(ThemeManager.CUST_ACCENT);
        amtLabel.setFont(ThemeManager.serifFont(Font.BOLD, 16));
        summary.add(amtLabel);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);

        JPanel radios = new JPanel();
        radios.setLayout(new BoxLayout(radios, BoxLayout.Y_AXIS));
        radios.setBackground(Color.WHITE);
        radios.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 10, 14));

        ButtonGroup group = new ButtonGroup();
        for (JRadioButton rb : new JRadioButton[]{cardRadio, upiRadio, hotelRadio}) {
            rb.setOpaque(false);
            rb.setFont(ThemeManager.sansFont(Font.BOLD, 12));
            rb.setForeground(ThemeManager.CUST_TEXT);
            group.add(rb);
            radios.add(rb);
            radios.add(Box.createVerticalStrut(4));
        }

        JPanel cardForm = new JPanel();
        cardForm.setLayout(new BoxLayout(cardForm, BoxLayout.Y_AXIS));
        cardForm.setBackground(Color.WHITE);
        cardForm.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 14, 16));
        addField(cardForm, "Card Number (13-19 digits, never stored in full)", cardNumberField);

        JPanel row = new JPanel(new GridLayout(1, 2, 10, 0));
        row.setOpaque(false);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        JPanel expBox = new JPanel(new BorderLayout(0, 4));
        expBox.setOpaque(false);
        expBox.add(muted("Expiry (MM/YY)"), BorderLayout.NORTH);
        expBox.add(expiryField, BorderLayout.CENTER);
        JPanel cvvBox = new JPanel(new BorderLayout(0, 4));
        cvvBox.setOpaque(false);
        cvvBox.add(muted("CVV"), BorderLayout.NORTH);
        cvvBox.add(cvvField, BorderLayout.CENTER);
        row.add(expBox);
        row.add(cvvBox);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 56));
        cardForm.add(row);

        JPanel upiForm = new JPanel();
        upiForm.setLayout(new BoxLayout(upiForm, BoxLayout.Y_AXIS));
        upiForm.setBackground(Color.WHITE);
        upiForm.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 14, 16));
        addField(upiForm, "UPI Virtual Payment Address (e.g. guest@okaxis)", upiField);

        JPanel hotelForm = new JPanel(new BorderLayout());
        hotelForm.setBackground(Color.WHITE);
        hotelForm.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 16, 16));
        JLabel hotelNote = new JLabel(
            "<html>Your room will be reserved immediately. Settle " + MoneyUtil.formatPaise(totalPaise)
                + " at the reception desk upon check-in.</html>"
        );
        hotelNote.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        hotelNote.setForeground(ThemeManager.CUST_TEXT);
        hotelForm.add(hotelNote, BorderLayout.CENTER);

        methodPanel.add(cardForm, "CARD");
        methodPanel.add(upiForm, "UPI");
        methodPanel.add(hotelForm, "HOTEL");

        cardRadio.addActionListener(e -> {
            methodCards.show(methodPanel, "CARD");
            payBtn.setText("Confirm & Pay");
        });
        upiRadio.addActionListener(e -> {
            methodCards.show(methodPanel, "UPI");
            payBtn.setText("Confirm & Pay");
        });
        hotelRadio.addActionListener(e -> {
            methodCards.show(methodPanel, "HOTEL");
            payBtn.setText("Confirm Reservation");
        });

        center.add(radios, BorderLayout.NORTH);
        center.add(methodPanel, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        JButton cancelBtn = UiUtil.secondaryButton("Cancel", ThemeManager.CUST_TEXT, ThemeManager.CUST_BORDER);
        cancelBtn.addActionListener(e -> dispose());
        payBtn.addActionListener(e -> submitPayment());
        footer.add(cancelBtn);
        footer.add(payBtn);

        root.add(summary, BorderLayout.NORTH);
        root.add(center, BorderLayout.CENTER);
        root.add(footer, BorderLayout.SOUTH);
        setContentPane(root);
    }

    private void submitPayment() {
        PaymentMethod method;
        String credential;

        if (cardRadio.isSelected()) {
            method = PaymentMethod.CARD;
            credential = cardNumberField.getText();
            if (!LuhnValidator.isValid(credential)) {
                Toast.show(this, "Enter a valid card number (Luhn check failed)", Toast.Type.WARNING);
                return;
            }
            String expiry = expiryField.getText().trim();
            if (!expiry.matches("^(0[1-9]|1[0-2])/[0-9]{2}$")) {
                Toast.show(this, "Enter card expiry in MM/YY format", Toast.Type.WARNING);
                return;
            }
            char[] cvv = cvvField.getPassword();
            boolean validCvv = cvv.length >= 3 && cvv.length <= 4;
            java.util.Arrays.fill(cvv, '\0');
            if (!validCvv) {
                Toast.show(this, "Enter a valid 3 or 4 digit CVV", Toast.Type.WARNING);
                return;
            }
        } else if (upiRadio.isSelected()) {
            method = PaymentMethod.UPI;
            credential = upiField.getText();
        } else {
            method = PaymentMethod.PAY_AT_HOTEL;
            credential = null;
        }

        SwingWorkerRunner.run(
            this,
            () -> payBtn.setEnabled(false),
            () -> controller.createBooking(room.id(), checkIn, checkOut, method, credential),
            booking -> {
                this.confirmedBooking = booking;
                dispose();
            },
            () -> payBtn.setEnabled(true)
        );
    }

    public BookingView getConfirmedBooking() {
        return confirmedBooking;
    }

    private static void addField(JPanel panel, String labelText, JTextField field) {
        JLabel lbl = muted(labelText);
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        field.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(lbl);
        panel.add(Box.createVerticalStrut(4));
        panel.add(field);
        panel.add(Box.createVerticalStrut(10));
    }

    private static JLabel muted(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.sansFont(Font.PLAIN, 12));
        l.setForeground(ThemeManager.CUST_MUTED);
        return l;
    }

    private static JLabel bold(String text) {
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.CUST_TEXT);
        return l;
    }
}