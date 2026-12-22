package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.BookingStatus;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.User;
import com.codealpha.hotel.util.DateUtil;
import com.codealpha.hotel.util.MoneyUtil;
import com.codealpha.hotel.view.common.AnimatedCard;
import com.codealpha.hotel.view.common.DatePickerField;
import com.codealpha.hotel.view.common.SwingWorkerRunner;
import com.codealpha.hotel.view.common.ThemeManager;
import com.codealpha.hotel.view.common.Toast;
import com.codealpha.hotel.view.common.UiUtil;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.Timer;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

public class CustomerHomePanel extends JPanel {

    @FunctionalInterface
    public interface QuickSearchListener {
        void onQuickSearch(LocalDate checkIn, LocalDate checkOut, String category);
    }

    private static final DateTimeFormatter CLOCK_FMT = DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy  ·  HH:mm:ss");

    private final CustomerController controller;
    private final QuickSearchListener quickSearchListener;

    private final JLabel greetingLabel = new JLabel();
    private final JLabel clockLabel = new JLabel();
    private final JLabel totalBookingsVal = new JLabel("0");
    private final JLabel upcomingCountVal = new JLabel("0");
    private final JLabel totalNightsVal = new JLabel("0");
    private final JPanel upcomingBody = new JPanel(new BorderLayout(0, 8));

    private final DatePickerField checkInPicker = new DatePickerField(DateUtil.today().plusDays(1));
    private final DatePickerField checkOutPicker = new DatePickerField(DateUtil.today().plusDays(3));
    private final JComboBox<String> categoryBox = new JComboBox<>(new String[]{"ALL", "STANDARD", "DELUXE", "EXECUTIVE", "SUITE"});

    public CustomerHomePanel(CustomerController controller, QuickSearchListener quickSearchListener) {
        this.controller = controller;
        this.quickSearchListener = quickSearchListener;
        buildUi();
        startClock();
        refresh();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 18));
        setBackground(ThemeManager.CUST_BG);
        setBorder(BorderFactory.createEmptyBorder(26, 28, 26, 28));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        JPanel leftHead = new JPanel();
        leftHead.setOpaque(false);
        leftHead.setLayout(new BoxLayout(leftHead, BoxLayout.Y_AXIS));

        greetingLabel.setFont(ThemeManager.serifFont(Font.BOLD, 28));
        greetingLabel.setForeground(ThemeManager.CUST_TEXT);

        clockLabel.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
        clockLabel.setForeground(ThemeManager.CUST_MUTED);

        leftHead.add(greetingLabel);
        leftHead.add(Box.createVerticalStrut(4));
        leftHead.add(clockLabel);

        header.add(leftHead, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));

        JPanel statsRow = new JPanel(new GridLayout(1, 3, 16, 0));
        statsRow.setOpaque(false);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 112));
        statsRow.add(statCard("Total Reservations", totalBookingsVal));
        statsRow.add(statCard("Active Stays", upcomingCountVal));
        statsRow.add(statCard("Nights Reserved", totalNightsVal));
        content.add(statsRow);
        content.add(Box.createVerticalStrut(18));

        JPanel twoCol = new JPanel(new GridLayout(1, 2, 18, 0));
        twoCol.setOpaque(false);

        AnimatedCard upcomingCard = new AnimatedCard(new BorderLayout(0, 12));
        upcomingCard.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        JLabel upTitle = new JLabel("Your Upcoming Stay");
        upTitle.setFont(ThemeManager.serifFont(Font.BOLD, 18));
        upTitle.setForeground(ThemeManager.CUST_TEXT);
        upcomingCard.add(upTitle, BorderLayout.NORTH);
        upcomingBody.setOpaque(false);
        upcomingCard.add(upcomingBody, BorderLayout.CENTER);

        AnimatedCard searchCard = new AnimatedCard(new BorderLayout(0, 12));
        searchCard.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        JLabel searchTitle = new JLabel("Quick Room Search");
        searchTitle.setFont(ThemeManager.serifFont(Font.BOLD, 18));
        searchTitle.setForeground(ThemeManager.CUST_TEXT);
        searchCard.add(searchTitle, BorderLayout.NORTH);

        JPanel searchForm = new JPanel();
        searchForm.setOpaque(false);
        searchForm.setLayout(new BoxLayout(searchForm, BoxLayout.Y_AXIS));

        addSearchRow(searchForm, "Check-In Date", checkInPicker);
        addSearchRow(searchForm, "Check-Out Date", checkOutPicker);
        addSearchRow(searchForm, "Room Category", categoryBox);

        JButton findBtn = UiUtil.primaryButton("Search Available Rooms", ThemeManager.CUST_ACCENT, ThemeManager.CUST_ACCENT_HOVER);
        findBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        findBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        findBtn.addActionListener(e -> triggerQuickSearch());
        searchForm.add(Box.createVerticalStrut(6));
        searchForm.add(findBtn);

        searchCard.add(searchForm, BorderLayout.CENTER);

        twoCol.add(upcomingCard);
        twoCol.add(searchCard);
        content.add(twoCol);

        add(content, BorderLayout.CENTER);
    }

    public void refresh() {
        updateGreeting();
        SwingWorkerRunner.run(
            this,
            null,
            () -> {
                Optional<BookingView> upcoming = controller.getUpcomingStay();
                List<BookingView> all = controller.getMyBookings();
                List<String> cats = controller.getActiveCategories();
                return new Object[]{upcoming, all, cats};
            },
            data -> {
                @SuppressWarnings("unchecked")
                Optional<BookingView> upcoming = (Optional<BookingView>) data[0];
                @SuppressWarnings("unchecked")
                List<BookingView> all = (List<BookingView>) data[1];
                @SuppressWarnings("unchecked")
                List<String> cats = (List<String>) data[2];

                long activeCount = all.stream().filter(b -> b.status().occupiesInventory()).count();
                long totalNights = all.stream()
                    .filter(b -> b.status() != BookingStatus.CANCELLED)
                    .mapToLong(BookingView::nights)
                    .sum();

                UiUtil.animateCountUp(totalBookingsVal, all.size(), String::valueOf, 450);
                UiUtil.animateCountUp(upcomingCountVal, activeCount, String::valueOf, 450);
                UiUtil.animateCountUp(totalNightsVal, totalNights, String::valueOf, 450);

                Object prev = categoryBox.getSelectedItem();
                categoryBox.removeAllItems();
                categoryBox.addItem("ALL");
                for (String c : cats) {
                    categoryBox.addItem(c);
                }
                if (prev != null) {
                    categoryBox.setSelectedItem(prev);
                }

                renderUpcoming(upcoming);
            },
            null
        );
    }

    private void renderUpcoming(Optional<BookingView> upcomingOpt) {
        upcomingBody.removeAll();
        if (upcomingOpt.isEmpty()) {
            JLabel empty = new JLabel(
                "<html>No upcoming reservations yet. Use Quick Search to plan your next relaxing stay.</html>"
            );
            empty.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
            empty.setForeground(ThemeManager.CUST_MUTED);
            upcomingBody.add(empty, BorderLayout.CENTER);
        } else {
            BookingView bv = upcomingOpt.get();
            JPanel details = new JPanel();
            details.setOpaque(false);
            details.setLayout(new BoxLayout(details, BoxLayout.Y_AXIS));

            JLabel code = new JLabel(bv.bookingCode() + " · " + bv.status().name());
            code.setFont(ThemeManager.sansFont(Font.BOLD, 12));
            code.setForeground(ThemeManager.CUST_ACCENT);

            JLabel room = new JLabel("Room " + bv.roomNumber() + " — " + bv.roomCategory());
            room.setFont(ThemeManager.serifFont(Font.BOLD, 17));
            room.setForeground(ThemeManager.CUST_TEXT);

            JLabel dates = new JLabel(
                DateUtil.formatDisplay(bv.checkIn()) + " → " + DateUtil.formatDisplay(bv.checkOut())
                    + " (" + bv.nights() + " nights)"
            );
            dates.setFont(ThemeManager.sansFont(Font.PLAIN, 13));
            dates.setForeground(ThemeManager.CUST_TEXT);

            JLabel amount = new JLabel("Total: " + MoneyUtil.formatPaise(bv.amount()) + " (" + bv.paymentStatus() + ")");
            amount.setFont(ThemeManager.sansFont(Font.BOLD, 12));
            amount.setForeground(ThemeManager.CUST_MUTED);

            details.add(code);
            details.add(Box.createVerticalStrut(6));
            details.add(room);
            details.add(Box.createVerticalStrut(6));
            details.add(dates);
            details.add(Box.createVerticalStrut(8));
            details.add(amount);
            upcomingBody.add(details, BorderLayout.CENTER);
        }
        upcomingBody.revalidate();
        upcomingBody.repaint();
    }

    private void triggerQuickSearch() {
        try {
            LocalDate in = checkInPicker.getDate();
            LocalDate out = checkOutPicker.getDate();
            if (in.isBefore(DateUtil.today())) {
                Toast.show(this, "Check-in date cannot be in the past", Toast.Type.WARNING);
                return;
            }
            if (!out.isAfter(in)) {
                Toast.show(this, "Check-out date must be after check-in date", Toast.Type.WARNING);
                return;
            }
            String cat = String.valueOf(categoryBox.getSelectedItem());
            quickSearchListener.onQuickSearch(in, out, cat);
        } catch (IllegalArgumentException ex) {
            Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
        }
    }

    private void updateGreeting() {
        User user = controller.getCurrentUser();
        String name = user != null ? user.fullName().split("\\s+")[0] : "Guest";
        int hour = LocalTime.now().getHour();
        String salutation = hour < 12 ? "Good morning" : (hour < 17 ? "Good afternoon" : "Good evening");
        greetingLabel.setText(salutation + ", " + name);
    }

    private void startClock() {
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT));
        Timer timer = new Timer(1000, e -> clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT)));
        timer.start();
    }

    private static AnimatedCard statCard(String title, JLabel valueLabel) {
        AnimatedCard card = new AnimatedCard(new BorderLayout(0, 6));
        card.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        JLabel titleLbl = new JLabel(title);
        titleLbl.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        titleLbl.setForeground(ThemeManager.CUST_MUTED);

        valueLabel.setFont(ThemeManager.serifFont(Font.BOLD, 28));
        valueLabel.setForeground(ThemeManager.CUST_ACCENT);

        card.add(titleLbl, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private static void addSearchRow(JPanel form, String label, Component comp) {
        JLabel l = new JLabel(label);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.CUST_TEXT);
        l.setAlignmentX(Component.LEFT_ALIGNMENT);
        if (comp instanceof javax.swing.JComponent jc) {
            jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            jc.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        }
        form.add(l);
        form.add(Box.createVerticalStrut(4));
        form.add(comp);
        form.add(Box.createVerticalStrut(10));
    }
}