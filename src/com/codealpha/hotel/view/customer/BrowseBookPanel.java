package com.codealpha.hotel.view.customer;

import com.codealpha.hotel.controller.CustomerController;
import com.codealpha.hotel.model.BookingView;
import com.codealpha.hotel.model.Room;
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
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JToggleButton;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class BrowseBookPanel extends JPanel {

    private final CustomerController controller;
    private final Runnable onBookingCompleted;

    private final DatePickerField checkInPicker = new DatePickerField(DateUtil.today().plusDays(1));
    private final DatePickerField checkOutPicker = new DatePickerField(DateUtil.today().plusDays(3));
    private final JSpinner guestsSpinner = new JSpinner(new SpinnerNumberModel(2, 1, 10, 1));
    private final JButton searchBtn = UiUtil.primaryButton(
        "Check Availability",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );

    private final JPanel chipsBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 4));
    private final JPanel tilesGrid = new JPanel(new GridLayout(0, 2, 14, 14));
    private final List<RoomTileCard> tileCards = new ArrayList<>();

    private final JLabel selectedRoomLabel = new JLabel("No room selected");
    private final JLabel selectedDatesLabel = new JLabel("-");
    private final JLabel selectedNightsLabel = new JLabel("-");
    private final JLabel selectedRateLabel = new JLabel("-");
    private final JLabel totalAmountLabel = new JLabel("₹0.00");
    private final JButton proceedBtn = UiUtil.primaryButton(
        "Proceed to Payment",
        ThemeManager.CUST_ACCENT,
        ThemeManager.CUST_ACCENT_HOVER
    );

    private String activeCategory = "ALL";
    private Room selectedRoom;
    private LocalDate lastSearchedIn;
    private LocalDate lastSearchedOut;

    public BrowseBookPanel(CustomerController controller, Runnable onBookingCompleted) {
        this.controller = controller;
        this.onBookingCompleted = onBookingCompleted;
        buildUi();
        loadCategoriesAndSearch();
    }

    private void buildUi() {
        setLayout(new BorderLayout(0, 14));
        setBackground(ThemeManager.CUST_BG);
        setBorder(BorderFactory.createEmptyBorder(22, 26, 22, 26));

        JPanel top = new JPanel(new BorderLayout(0, 10));
        top.setOpaque(false);

        JLabel heading = new JLabel("Browse & Book Rooms");
        heading.setFont(ThemeManager.serifFont(Font.BOLD, 24));
        heading.setForeground(ThemeManager.CUST_TEXT);
        top.add(heading, BorderLayout.NORTH);

        AnimatedCard searchBar = new AnimatedCard(new FlowLayout(FlowLayout.LEFT, 12, 6));
        searchBar.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        searchBar.add(labeled("Check-In:", checkInPicker));
        searchBar.add(labeled("Check-Out:", checkOutPicker));
        guestsSpinner.setPreferredSize(new Dimension(64, 28));
        searchBar.add(labeled("Guests:", guestsSpinner));
        searchBtn.addActionListener(e -> performSearch());
        searchBar.add(searchBtn);

        JPanel filterWrap = new JPanel(new BorderLayout(0, 6));
        filterWrap.setOpaque(false);
        filterWrap.add(searchBar, BorderLayout.NORTH);
        chipsBar.setOpaque(false);
        filterWrap.add(chipsBar, BorderLayout.CENTER);
        top.add(filterWrap, BorderLayout.CENTER);

        add(top, BorderLayout.NORTH);

        JPanel gridContainer = new JPanel(new BorderLayout());
        gridContainer.setOpaque(false);
        tilesGrid.setOpaque(false);
        gridContainer.add(tilesGrid, BorderLayout.NORTH);

        AnimatedCard summaryPanel = new AnimatedCard(new BorderLayout(0, 12));
        summaryPanel.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_ACCENT);
        summaryPanel.setPreferredSize(new Dimension(285, 340));

        JLabel sumTitle = new JLabel("Reservation Summary");
        sumTitle.setFont(ThemeManager.serifFont(Font.BOLD, 18));
        sumTitle.setForeground(ThemeManager.CUST_TEXT);

        JPanel sumBody = new JPanel();
        sumBody.setOpaque(false);
        sumBody.setLayout(new BoxLayout(sumBody, BoxLayout.Y_AXIS));

        addSummaryRow(sumBody, "Selected Room", selectedRoomLabel);
        addSummaryRow(sumBody, "Stay Dates", selectedDatesLabel);
        addSummaryRow(sumBody, "Nights", selectedNightsLabel);
        addSummaryRow(sumBody, "Nightly Rate", selectedRateLabel);

        sumBody.add(Box.createVerticalStrut(10));
        JLabel totHdr = new JLabel("Total Amount");
        totHdr.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        totHdr.setForeground(ThemeManager.CUST_MUTED);
        totalAmountLabel.setFont(ThemeManager.serifFont(Font.BOLD, 24));
        totalAmountLabel.setForeground(ThemeManager.CUST_ACCENT);
        sumBody.add(totHdr);
        sumBody.add(totalAmountLabel);

        proceedBtn.setEnabled(false);
        proceedBtn.addActionListener(e -> openPaymentDialog());

        summaryPanel.add(sumTitle, BorderLayout.NORTH);
        summaryPanel.add(sumBody, BorderLayout.CENTER);
        summaryPanel.add(proceedBtn, BorderLayout.SOUTH);

        JPanel rightWrap = new JPanel(new BorderLayout());
        rightWrap.setOpaque(false);
        rightWrap.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        rightWrap.add(summaryPanel, BorderLayout.NORTH);

        add(UiUtil.cleanScrollPane(gridContainer, ThemeManager.CUST_BG), BorderLayout.CENTER);
        add(rightWrap, BorderLayout.EAST);
    }

    public void applySearchCriteria(LocalDate checkIn, LocalDate checkOut, String category) {
        checkInPicker.setDate(checkIn);
        checkOutPicker.setDate(checkOut);
        activeCategory = (category == null || category.isBlank()) ? "ALL" : category.toUpperCase();
        loadCategoriesAndSearch();
    }

    private void loadCategoriesAndSearch() {
        SwingWorkerRunner.run(
            this,
            null,
            controller::getActiveCategories,
            categories -> {
                rebuildChips(categories);
                performSearch();
            },
            null
        );
    }

    private void rebuildChips(List<String> categories) {
        chipsBar.removeAll();
        ButtonGroup group = new ButtonGroup();
        List<String> all = new ArrayList<>();
        all.add("ALL");
        for (String c : categories) {
            if (!all.contains(c.toUpperCase())) {
                all.add(c.toUpperCase());
            }
        }

        for (String cat : all) {
            JToggleButton chip = new JToggleButton("ALL".equals(cat) ? "All Rooms" : cat);
            chip.setFont(ThemeManager.sansFont(Font.BOLD, 11));
            chip.setFocusPainted(false);
            chip.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            boolean isSel = cat.equalsIgnoreCase(activeCategory);
            chip.setSelected(isSel);
            styleChip(chip, isSel);
            chip.addActionListener(e -> {
                activeCategory = cat;
                for (Component comp : chipsBar.getComponents()) {
                    if (comp instanceof JToggleButton tb) {
                        styleChip(tb, tb == chip);
                    }
                }
                performSearch();
            });
            group.add(chip);
            chipsBar.add(chip);
        }
        chipsBar.revalidate();
        chipsBar.repaint();
    }

    private static void styleChip(JToggleButton chip, boolean selected) {
        chip.setOpaque(true);
        if (selected) {
            chip.setBackground(ThemeManager.CUST_ACCENT);
            chip.setForeground(Color.WHITE);
            chip.setBorder(BorderFactory.createEmptyBorder(6, 14, 6, 14));
        } else {
            chip.setBackground(Color.WHITE);
            chip.setForeground(ThemeManager.CUST_TEXT);
            chip.setBorder(UiUtil.paddedLineBorder(ThemeManager.CUST_BORDER, 5, 13));
        }
    }

    public void performSearch() {
        LocalDate checkIn;
        LocalDate checkOut;
        try {
            checkIn = checkInPicker.getDate();
            checkOut = checkOutPicker.getDate();
        } catch (IllegalArgumentException ex) {
            Toast.show(this, ex.getMessage(), Toast.Type.WARNING);
            return;
        }
        int guests = (Integer) guestsSpinner.getValue();
        String category = activeCategory;

        SwingWorkerRunner.run(
            this,
            () -> searchBtn.setEnabled(false),
            () -> controller.findAvailableRooms(checkIn, checkOut, category, guests),
            rooms -> {
                this.lastSearchedIn = checkIn;
                this.lastSearchedOut = checkOut;
                renderRoomTiles(rooms);
            },
            () -> searchBtn.setEnabled(true)
        );
    }

    private void renderRoomTiles(List<Room> rooms) {
        tilesGrid.removeAll();
        tileCards.clear();
        selectedRoom = null;
        updateSummaryPanel();

        if (rooms.isEmpty()) {
            tilesGrid.setLayout(new GridLayout(1, 1));
            AnimatedCard empty = new AnimatedCard(new BorderLayout());
            empty.setCardColors(ThemeManager.CUST_SURFACE, ThemeManager.CUST_BORDER, ThemeManager.CUST_BORDER);
            JLabel msg = new JLabel("No rooms match your dates, category, or guest count. Try adjusting your filters.");
            msg.setFont(ThemeManager.sansFont(Font.PLAIN, 14));
            msg.setForeground(ThemeManager.CUST_MUTED);
            empty.add(msg, BorderLayout.CENTER);
            tilesGrid.add(empty);
        } else {
            tilesGrid.setLayout(new GridLayout(0, 2, 14, 14));
            for (Room r : rooms) {
                RoomTileCard tile = new RoomTileCard(r, false, this::selectRoom);
                tileCards.add(tile);
                tilesGrid.add(tile);
            }
        }
        tilesGrid.revalidate();
        tilesGrid.repaint();
    }

    private void selectRoom(Room room) {
        this.selectedRoom = room;
        for (RoomTileCard card : tileCards) {
            card.setSelected(card.getRoom().id() == room.id());
        }
        updateSummaryPanel();
    }

    private void updateSummaryPanel() {
        if (selectedRoom == null || lastSearchedIn == null || lastSearchedOut == null) {
            selectedRoomLabel.setText("No room selected");
            selectedDatesLabel.setText("-");
            selectedNightsLabel.setText("-");
            selectedRateLabel.setText("-");
            totalAmountLabel.setText("₹0.00");
            proceedBtn.setEnabled(false);
            return;
        }
        int nights = DateUtil.nightsBetween(lastSearchedIn, lastSearchedOut);
        long totalPaise = selectedRoom.pricePerNight() * nights;
        selectedRoomLabel.setText("Room " + selectedRoom.number() + " (" + selectedRoom.category() + ")");
        selectedDatesLabel.setText(DateUtil.formatIso(lastSearchedIn) + " → " + DateUtil.formatIso(lastSearchedOut));
        selectedNightsLabel.setText(nights + (nights == 1 ? " night" : " nights"));
        selectedRateLabel.setText(MoneyUtil.formatPaise(selectedRoom.pricePerNight()));
        UiUtil.animateCountUp(totalAmountLabel, totalPaise, MoneyUtil::formatPaise, 260);
        proceedBtn.setEnabled(true);
    }

    private void openPaymentDialog() {
        if (selectedRoom == null || lastSearchedIn == null || lastSearchedOut == null) {
            return;
        }
        JFrame owner = (JFrame) SwingUtilities.getWindowAncestor(this);
        PaymentDialog dialog = new PaymentDialog(owner, controller, selectedRoom, lastSearchedIn, lastSearchedOut);
        dialog.setVisible(true);

        BookingView confirmed = dialog.getConfirmedBooking();
        if (confirmed != null) {
            onBookingCompleted.run();
            performSearch();
            BookingReceiptDialog receipt = new BookingReceiptDialog(owner, controller, confirmed, true);
            receipt.setVisible(true);
        }
    }

    private static JPanel labeled(String text, Component comp) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        p.setOpaque(false);
        JLabel l = new JLabel(text);
        l.setFont(ThemeManager.sansFont(Font.BOLD, 12));
        l.setForeground(ThemeManager.CUST_TEXT);
        p.add(l);
        p.add(comp);
        return p;
    }

    private static void addSummaryRow(JPanel body, String key, JLabel val) {
        JLabel k = new JLabel(key);
        k.setFont(ThemeManager.sansFont(Font.PLAIN, 11));
        k.setForeground(ThemeManager.CUST_MUTED);
        k.setAlignmentX(Component.LEFT_ALIGNMENT);

        val.setFont(ThemeManager.sansFont(Font.BOLD, 13));
        val.setForeground(ThemeManager.CUST_TEXT);
        val.setAlignmentX(Component.LEFT_ALIGNMENT);

        body.add(k);
        body.add(val);
        body.add(Box.createVerticalStrut(10));
    }
}