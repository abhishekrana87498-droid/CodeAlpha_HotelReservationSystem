package com.codealpha.hotel.view;

import com.codealpha.hotel.model.RoomType;
import com.codealpha.hotel.service.PaymentService;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.LocalDate;
import javax.swing.*;
import javax.swing.Timer;
import javax.swing.table.DefaultTableModel;

public class MainView extends JFrame {
    public final JTextField checkIn = new JTextField(LocalDate.now().toString());
    public final JTextField checkOut = new JTextField(LocalDate.now().plusDays(1).toString());
    public final JTextField guest = new JTextField(), phone = new JTextField();
    public final JTextField payDetail = new JTextField(), filter = new JTextField(20);
    public final JComboBox<Object> type = new JComboBox<>(
            new Object[]{"All", RoomType.STANDARD, RoomType.DELUXE, RoomType.SUITE});
    public final JComboBox<PaymentService.Method> method = new JComboBox<>(PaymentService.Method.values());
    public final JButton search = new JButton("Search rooms"), book = new JButton("Pay and book");
    public final JButton receipt = new JButton("View receipt"), cancel = new JButton("Cancel booking");
    public final JToggleButton dark = new JToggleButton("Dark mode");
    public final JLabel available = stat(), active = stat(), revenue = stat();
    public final DefaultTableModel rooms = model("Room", "Type", "Max guests", "Rate (Rs.)", "Total (Rs.)");
    public final DefaultTableModel bookings =
            model("ID", "Guest", "Room", "Check-in", "Check-out", "Amount (Rs.)", "Status");
    public final JTable roomTable = table(rooms), bookingTable = table(bookings);

    private static final Color CLAY = new Color(0xB84E2C), SAND = new Color(0xF1E4D6);
    private int hovered;

    public MainView() {
        super("CodeAlpha Hotel Reservation System");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1060, 640));

        int hour = LocalTime.now().getHour();
        String hello = hour < 12 ? "Good morning." : hour < 17 ? "Good afternoon." : "Good evening.";
        JLabel clock = serif("", 26);
        Timer tick = new Timer(1000, e -> clock.setText(
                LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"))));
        tick.setInitialDelay(0);
        tick.start();
        JPanel head = new JPanel(new BorderLayout());
        head.add(serif(hello, 34));
        head.add(clock, BorderLayout.EAST);
        JPanel cards = new JPanel(new GridLayout(1, 3, 12, 0));
        cards.add(new Animations.Card("Rooms free today", available));
        cards.add(new Animations.Card("Confirmed bookings", active));
        cards.add(new Animations.Card("Booking value (Rs.)", revenue));
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.add(head, BorderLayout.NORTH);
        top.add(cards);

        // Room map: tiles are redrawn from the search results model
        JPanel map = new JPanel(new GridLayout(0, 4, 12, 12));
        for (int n : new int[]{101, 102, 103, 104, 201, 202, 203, -1, 301, 302}) {
            map.add(n < 0 ? new JLabel() : tile(n));
        }
        JLabel selected = serif("Pick a room", 28);
        rooms.addTableModelListener(e -> map.repaint());
        roomTable.getSelectionModel().addListSelectionListener(e -> {
            int row = roomTable.getSelectedRow();
            selected.setText(row < 0 ? "Pick a room" : "Room " + roomTable.getValueAt(row, 0));
            map.repaint();
        });

        JPanel form = new JPanel(new GridLayout(0, 2, 8, 8));
        form.setOpaque(false);
        field(form, "Check-in", checkIn);
        field(form, "Check-out", checkOut);
        field(form, "Category", type);
        field(form, "", search);
        field(form, "Guest name", guest);
        field(form, "Phone", phone);
        field(form, "Payment", method);
        field(form, "Card / UPI ID", payDetail);
        book.putClientProperty("FlatLaf.style", "background: #B84E2C; foreground: #FFFFFF");
        field(form, "", book);
        JPanel side = new JPanel(new BorderLayout(0, 12));
        side.putClientProperty("FlatLaf.style", "arc: 24; background: #F1E4D6");
        side.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        side.add(selected, BorderLayout.NORTH);
        side.add(wrap(form));
        side.setPreferredSize(new Dimension(360, 0));

        JPanel booking = new JPanel(new BorderLayout(16, 0));
        booking.add(wrap(map));
        booking.add(new JScrollPane(side), BorderLayout.EAST);

        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        bar.add(new JLabel("Filter:"));
        bar.add(filter);
        bar.add(receipt);
        bar.add(cancel);
        JPanel manage = new JPanel(new BorderLayout(0, 8));
        manage.add(bar, BorderLayout.NORTH);
        manage.add(new JScrollPane(bookingTable));

        CardLayout pages = new CardLayout();
        JPanel content = new JPanel(pages);
        content.add(booking, "rooms");
        content.add(manage, "reservations");

        JPanel nav = new JPanel(new GridLayout(0, 1, 0, 10));
        nav.setOpaque(false);
        JLabel brand = serif("CodeAlpha Stay", 20);
        brand.setForeground(Color.WHITE);
        nav.add(brand);
        for (String name : new String[]{"Rooms", "Reservations"}) {
            JButton button = new JButton(name);
            button.addActionListener(e -> pages.show(content, name.toLowerCase()));
            nav.add(button);
        }
        JPanel rail = wrap(nav);
        rail.setBackground(CLAY);
        rail.setBorder(BorderFactory.createEmptyBorder(20, 16, 20, 16));

        JPanel main = panel();
        main.add(top, BorderLayout.NORTH);
        main.add(content);
        JPanel root = new JPanel(new BorderLayout());
        root.add(rail, BorderLayout.WEST);
        root.add(main);
        setContentPane(root);
        pack();
        setSize(1200, 720);
        setLocationRelativeTo(null);
        setExtendedState(MAXIMIZED_BOTH);
    }

    private static JLabel serif(String text, int size) {
        JLabel l = new JLabel(text);
        l.setFont(new Font("Georgia", Font.PLAIN, size));
        return l;
    }

    /** Model row of a room in the search results, or -1. */
    private int rowOf(int number) {
        for (int i = 0; i < rooms.getRowCount(); i++)
            if ((int) rooms.getValueAt(i, 0) == number) return i;
        return -1;
    }

    private JComponent tile(int number) {
        JButton t = new JButton() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int row = rowOf(number);
                boolean chosen = row >= 0 && roomTable.getSelectedRow() == roomTable.convertRowIndexToView(row);
                int lift = hovered == number && row >= 0 ? 0 : 4;
                g2.setColor(chosen ? CLAY : row < 0 ? SAND : Color.WHITE);
                g2.fillRoundRect(0, lift, getWidth(), getHeight() - 4, 24, 24);
                g2.setColor(chosen ? Color.WHITE : new Color(0x3B241C));
                g2.setFont(new Font("Georgia", Font.PLAIN, 28));
                g2.drawString(String.valueOf(number), 16, lift + 38);
                g2.setFont(getFont());
                g2.drawString(row < 0 ? "Not in results" : rooms.getValueAt(row, 1) + " - Free", 16, lift + 62);
                g2.dispose();
            }
        };
        t.setPreferredSize(new Dimension(150, 88));
        t.setContentAreaFilled(false);
        t.setBorderPainted(false);
        t.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { hovered = number; t.repaint(); }
            @Override public void mouseExited(MouseEvent e) { hovered = 0; t.repaint(); }
        });
        t.addActionListener(e -> {
            int row = rowOf(number);
            if (row < 0) return;
            int view = roomTable.convertRowIndexToView(row);
            roomTable.setRowSelectionInterval(view, view);
        });
        return t;
    }

    private static JPanel wrap(JPanel inner) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.add(inner, BorderLayout.NORTH);
        return p;
    }

    private static JPanel panel() {
        JPanel p = new JPanel(new BorderLayout(16, 16));
        p.setBorder(BorderFactory.createEmptyBorder(20, 24, 20, 24));
        return p;
    }

    private static void field(JPanel p, String label, JComponent c) {
        p.add(new JLabel(label));
        p.add(c);
    }

    private static JLabel stat() {
        JLabel l = new JLabel("0");
        l.setFont(new Font("Georgia", Font.PLAIN, 30));
        l.setForeground(new Color(0xB84E2C));
        return l;
    }

    private static DefaultTableModel model(String... cols) {
        return new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
    }

    private static JTable table(DefaultTableModel m) {
        JTable t = new Animations.HoverTable(m);
        t.setRowHeight(30);
        t.setAutoCreateRowSorter(true);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        return t;
    }
}
