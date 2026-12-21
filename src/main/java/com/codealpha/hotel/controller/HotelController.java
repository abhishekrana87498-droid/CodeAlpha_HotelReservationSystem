package com.codealpha.hotel.controller;

import com.codealpha.hotel.model.*;
import com.codealpha.hotel.service.*;
import com.codealpha.hotel.view.Animations;
import com.codealpha.hotel.view.MainView;
import com.formdev.flatlaf.*;
import java.awt.*;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.regex.Pattern;
import javax.swing.*;
import javax.swing.event.*;
import javax.swing.table.TableRowSorter;

public class HotelController {
    private final HotelService service;
    private final MainView view;

    public HotelController(HotelService service, MainView view) {
        this.service = service;
        this.view = view;
        view.search.addActionListener(e -> run(this::search));
        view.book.addActionListener(e -> run(this::book));
        view.cancel.addActionListener(e -> run(this::cancel));
        view.receipt.addActionListener(e -> run(() -> showReceipt(selected())));
        view.dark.addActionListener(e -> {
            if (view.dark.isSelected()) FlatDarkLaf.setup(); else FlatLightLaf.setup();
            FlatLaf.updateUI();
        });
        view.filter.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { filter(); }
            public void removeUpdate(DocumentEvent e) { filter(); }
            public void changedUpdate(DocumentEvent e) { filter(); }
        });
        run(this::search);
        refresh();
    }

    private interface Action { void run() throws IOException; }

    /** Single place for exception handling. */
    private void run(Action a) {
        try { a.run(); }
        catch (DateTimeParseException e) { error("Use the date format yyyy-mm-dd"); }
        catch (IllegalArgumentException e) { error(e.getMessage()); }
        catch (IOException e) { error("File error: " + e.getMessage()); }
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(view, msg, "Please check", JOptionPane.WARNING_MESSAGE);
    }

    private LocalDate in() { return LocalDate.parse(view.checkIn.getText().trim()); }
    private LocalDate out() { return LocalDate.parse(view.checkOut.getText().trim()); }

    private void search() {
        RoomType t = view.type.getSelectedItem() instanceof RoomType r ? r : null;
        var found = service.search(t, in(), out());
        view.rooms.setRowCount(0);
        for (Room r : found)
            view.rooms.addRow(new Object[]{r.number(), r.type().label, r.type().guests,
                    r.type().rate, service.quote(r, in(), out())});
    }

    private void book() throws IOException {
        int row = view.roomTable.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select a room first");
        int number = (int) view.rooms.getValueAt(view.roomTable.convertRowIndexToModel(row), 0);
        Room room = service.room(number);
        LocalDate in = in(), out = out();
        service.search(null, in, out); // validates the dates before quoting
        int ok = JOptionPane.showConfirmDialog(view, "Book room " + number + " for Rs. "
                + service.quote(room, in, out) + "?", "Confirm payment", JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        Booking b = service.book(room, view.guest.getText().trim(), view.phone.getText().trim(), in, out,
                (PaymentService.Method) view.method.getSelectedItem(), view.payDetail.getText());
        view.guest.setText("");
        view.phone.setText("");
        view.payDetail.setText("");
        search();
        refresh();
        showReceipt(b);
    }

    private Booking selected() {
        int row = view.bookingTable.getSelectedRow();
        if (row < 0) throw new IllegalArgumentException("Select a reservation first");
        Object id = view.bookings.getValueAt(view.bookingTable.convertRowIndexToModel(row), 0);
        return service.bookings().stream().filter(b -> b.id().equals(id)).findFirst().orElseThrow();
    }

    private void cancel() throws IOException {
        Booking b = selected();
        int ok = JOptionPane.showConfirmDialog(view, "Cancel booking " + b.id() + "?", "Confirm",
                JOptionPane.YES_NO_OPTION);
        if (ok != JOptionPane.YES_OPTION) return;
        service.cancel(b.id());
        refresh();
        run(this::search);
    }

    private void showReceipt(Booking b) throws IOException {
        Room r = service.room(b.room());
        String text = """
                CODEALPHA HOTEL - BOOKING RECEIPT
                ---------------------------------
                Booking ID : %s
                Status     : %s
                Guest      : %s
                Phone      : %s
                Room       : %d (%s)
                Check-in   : %s
                Check-out  : %s
                Amount     : Rs. %d
                Payment    : %s
                """.formatted(b.id(), b.status(), b.guest(), b.phone(), b.room(), r.type().label,
                b.checkIn(), b.checkOut(), b.amount(), b.payment());
        JTextArea area = new JTextArea(text);
        area.setEditable(false);
        area.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 14));
        Object[] options = {"Open Excel file", "Close"};
        int choice = JOptionPane.showOptionDialog(view, area, "Receipt", JOptionPane.DEFAULT_OPTION,
                JOptionPane.PLAIN_MESSAGE, null, options, options[1]);
        if (choice == 0) Desktop.getDesktop().open(ExcelExporter.FILE.toFile());
    }

    /** The booking is already saved, so an Excel problem is only a warning. */
    private void updateExcel() {
        try { ExcelExporter.export(service); }
        catch (IOException e) { error("Excel file not updated. Close it in Excel, then restart the app."); }
    }

    private void refresh() {
        view.bookings.setRowCount(0);
        long count = 0, total = 0;
        for (Booking b : service.bookings()) {
            view.bookings.addRow(new Object[]{b.id(), b.guest(), b.room(), b.checkIn(),
                    b.checkOut(), b.amount(), b.status()});
            if (!b.cancelled()) { count++; total += b.amount(); }
        }
        Animations.countUp(view.available, service.availableToday());
        Animations.countUp(view.active, count);
        Animations.countUp(view.revenue, total);
        updateExcel();
    }

    @SuppressWarnings("unchecked")
    private void filter() {
        var sorter = (TableRowSorter<javax.swing.table.TableModel>) view.bookingTable.getRowSorter();
        sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(view.filter.getText())));
    }
}
